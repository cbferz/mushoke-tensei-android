package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.VertexAttributes
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import java.util.Random
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

internal class WorldScreen(private val game: MushokuGame) : ScreenAdapter() {
    private val modelBatch = ModelBatch()
    private val environment = Environment()
    private val environmentCycle = EnvironmentCycle(environment)
    private val audioManager = AudioManager()
    private var weatherLabel = "CLEAR"
    private val camera = PerspectiveCamera(GameConfig.CAMERA_FIELD_OF_VIEW_DEGREES, 1f, 1f)
    private val world = ChunkWorld()
    private val savedData = LocalSave.load()
    private val playerPosition = Vector3(savedData.playerX, 0f, savedData.playerZ)
    private val playerModels = mutableListOf<Model>()
    private val playerInstances = mutableListOf<ModelInstance>()
    private val overlayBatch = SpriteBatch()
    private val shapes = ShapeRenderer()
    private val font = BitmapFont()
    private var mana = savedData.mana
    private var collectedSeeds = savedData.collectedSeeds
    private var questStage = savedData.questStage
    private var autosaveTimer = 0f
    private val actorModels = mutableListOf<Model>()
    private val actorInstances = mutableListOf<ModelInstance>()
    private val seedPositions = listOf(Vector2(4f, 2f), Vector2(10f, 5f), Vector2(-5f, 7f))
    private val collectedSeedIds = mutableSetOf<Int>().apply { addAll(0 until savedData.collectedSeeds) }
    private var spellCooldown = 0f
    private var wardTime = 0f
    private var spellModel: Model? = null
    private var spellInstance: ModelInstance? = null
    private var spellPulse = 0f
    private val joystickCenter = Vector2()
    private val joystickVector = Vector2()
    private val joystickRadius = 78f
    private val activePointers = mutableMapOf<Int, Vector2>()
    private var joystickPointer = -1
    private var cameraPointer = -1
    private var sprintPointer = -1
    private var yaw = 35f
    private var pitch = 18f
    private var cameraDistance = GameConfig.CAMERA_FOLLOW_DISTANCE
    private var lastCameraX = 0f
    private var lastCameraY = 0f
    private var sprinting = false
    private var jumpRequested = false
    private var verticalVelocity = 0f
    private var grounded = true
    private var statusMessage = "Explore the valley"
    private var messageTimer = 3f
    private var disposed = false

    private val input = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            val x = screenX.toFloat()
            val y = Gdx.graphics.height - screenY.toFloat()
            activePointers[pointer] = Vector2(x, y)
            if (x < Gdx.graphics.width * 0.42f && y < Gdx.graphics.height * 0.58f && joystickPointer == -1) {
                joystickPointer = pointer
                joystickCenter.set(Gdx.graphics.width * 0.14f, Gdx.graphics.height * 0.19f)
                updateJoystick(x, y)
            } else if (x > Gdx.graphics.width * 0.58f) {
                if (isInside(x, y, 0.86f, 0.2f)) {
                    jumpRequested = true
                } else if (isInside(x, y, 0.86f, 0.42f)) {
                    sprinting = true
                    sprintPointer = pointer
                } else if (isInside(x, y, 0.86f, 0.64f)) {
                    handleInteraction()
                } else if (isInside(x, y, 0.86f, 0.84f)) {
                    castWard()
                } else {
                    cameraPointer = pointer
                    lastCameraX = x
                    lastCameraY = y
                }
            }
            return true
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            val x = screenX.toFloat()
            val y = Gdx.graphics.height - screenY.toFloat()
            activePointers[pointer]?.set(x, y)
            if (pointer == joystickPointer) {
                updateJoystick(x, y)
            } else if (pointer == cameraPointer) {
                yaw = (yaw - (x - lastCameraX) * 0.25f) % 360f
                pitch = (pitch + (y - lastCameraY) * 0.16f).coerceIn(9f, 54f)
                lastCameraX = x
                lastCameraY = y
            }
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            activePointers.remove(pointer)
            if (pointer == joystickPointer) {
                joystickPointer = -1
                joystickVector.setZero()
            }
            if (pointer == cameraPointer) cameraPointer = -1
            if (pointer == sprintPointer) {
                sprintPointer = -1
                sprinting = false
            }
            if (activePointers.isEmpty()) sprinting = false
            return true
        }

        override fun keyDown(keycode: Int): Boolean {
            if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
                game.returnToMenu()
                return true
            }
            if (keycode == Input.Keys.SPACE) jumpRequested = true
            if (keycode == Input.Keys.SHIFT_LEFT || keycode == Input.Keys.SHIFT_RIGHT) sprinting = true
            return false
        }

        override fun keyUp(keycode: Int): Boolean {
            if (keycode == Input.Keys.SHIFT_LEFT || keycode == Input.Keys.SHIFT_RIGHT) sprinting = false
            return false
        }

        override fun scrolled(amountX: Float, amountY: Float): Boolean {
            cameraDistance = (cameraDistance + amountY * 0.65f).coerceIn(3.5f, 11f)
            return true
        }
    }

    override fun show() {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        audioManager.startAmbient()
        weatherLabel = environmentCycle.weatherLabel()
        createPlayer()
        world.updateAround(playerPosition)
        updateCamera(Gdx.graphics.width, Gdx.graphics.height)
        Gdx.input.inputProcessor = input
    }

    private fun createVillageActors() {
        val builder = ModelBuilder()
        val usage = VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
        val guideBody = builder.createBox(0.7f, 1.1f, 0.45f,
            Material(ColorAttribute.createDiffuse(Color(0.68f, 0.48f, 0.24f, 1f))), usage)
        val guideHead = builder.createSphere(0.42f, 0.42f, 0.42f, 12, 12,
            Material(ColorAttribute.createDiffuse(Color(0.78f, 0.63f, 0.48f, 1f))), usage)
        val seed = builder.createSphere(0.38f, 0.38f, 0.38f, 12, 12,
            Material(ColorAttribute.createDiffuse(Color(0.35f, 0.85f, 0.95f, 1f))), usage)
        actorModels += listOf(guideBody, guideHead, seed)
        actorInstances += ModelInstance(guideBody).apply { transform.setToTranslation(6f, 0.75f, 0f) }
        actorInstances += ModelInstance(guideHead).apply { transform.setToTranslation(6f, 1.52f, 0f) }
        seedPositions.forEachIndexed { index, pos ->
            if (index >= collectedSeeds) {
                actorInstances += ModelInstance(seed).apply {
                    transform.setToTranslation(pos.x, 0.45f, pos.y)
                }
            }
        }
    }

    private fun handleInteraction() {
        val guideDistance = Vector2(playerPosition.x, playerPosition.z).dst2(6f, 0f)
        if (guideDistance < 12.25f) {
            if (questStage == 0) {
                questStage = 1
                statusMessage = "Guide: Find the three Aether Seeds in the valley."
            } else if (collectedSeeds >= 3) {
                questStage = 2
                statusMessage = "Quest complete! The guide thanks you."
            } else {
                statusMessage = "Guide: The valley holds ${3 - collectedSeeds} more Aether Seeds."
            }
            messageTimer = 4f
            saveProgress()
            return
        }
        val player2 = Vector2(playerPosition.x, playerPosition.z)
        val nearest = seedPositions.indices
            .filter { it !in collectedSeedIds }
            .minByOrNull { player2.dst2(seedPositions[it]) }
        if (nearest != null && player2.dst2(seedPositions[nearest]) < 9f) {
            collectedSeedIds += nearest
            collectedSeeds = collectedSeedIds.size.coerceAtMost(3)
            statusMessage = "Aether Seed collected ($collectedSeeds/3)."
            messageTimer = 3f
            rebuildSeedActors()
            saveProgress()
        } else {
            statusMessage = "Nothing to interact with nearby."
            messageTimer = 2f
        }
    }

    private fun rebuildSeedActors() {
        while (actorInstances.size > 2) actorInstances.removeAt(actorInstances.lastIndex)
        seedPositions.forEachIndexed { index, pos ->
            if (index !in collectedSeedIds) actorInstances += ModelInstance(actorModels[2]).apply {
                transform.setToTranslation(pos.x, 0.45f, pos.y)
            }
        }
    }

    private fun saveProgress() {
        LocalSave.store(SaveData(playerPosition.x, playerPosition.z, mana, collectedSeeds, questStage))
    }

    private fun createMagicVisual() {
        spellModel = ModelBuilder().createSphere(
            1.1f, 1.1f, 1.1f, 16, 16,
            Material(ColorAttribute.createDiffuse(Color(0.25f, 0.78f, 1f, 0.55f))),
            VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
        )
        spellInstance = ModelInstance(spellModel)
    }

    private fun castWard() {
        if (spellCooldown > 0f) {
            statusMessage = "Magic is recovering."
        } else if (mana < 25f) {
            statusMessage = "Not enough mana."
        } else {
            mana -= 25f
            spellCooldown = 2.2f
            wardTime = 1.4f
            statusMessage = "Aether ward activated."
        }
        messageTimer = 2.5f
    }

    private fun createPlayer() {
        val builder = ModelBuilder()
        val attributes = VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
        val robe = builder.createBox(0.72f, 1.12f, 0.42f,
            Material(ColorAttribute.createDiffuse(Color(0.18f, 0.27f, 0.62f, 1f))), attributes)
        val head = builder.createBox(0.4f, 0.4f, 0.4f,
            Material(ColorAttribute.createDiffuse(Color(0.82f, 0.68f, 0.55f, 1f))), attributes)
        playerModels += listOf(robe, head)
        playerInstances += ModelInstance(robe)
        playerInstances += ModelInstance(head)
        syncPlayerModels()
    }

    private fun syncPlayerModels() {
        playerInstances[0].transform.setToTranslation(playerPosition.x, 0.78f + playerPosition.y, playerPosition.z)
        playerInstances[1].transform.setToTranslation(playerPosition.x, 1.55f + playerPosition.y, playerPosition.z)
    }

    private fun updateJoystick(x: Float, y: Float) {
        joystickVector.set(x - joystickCenter.x, y - joystickCenter.y)
        if (joystickVector.len2() > joystickRadius * joystickRadius) joystickVector.setLength(joystickRadius)
        joystickVector.scl(1f / joystickRadius)
    }

    private fun isInside(x: Float, y: Float, nx: Float, ny: Float): Boolean {
        val dx = x - Gdx.graphics.width * nx
        val dy = y - Gdx.graphics.height * ny
        return dx * dx + dy * dy < 68f * 68f
    }

    private fun updateCamera(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        camera.viewportWidth = width.toFloat()
        camera.viewportHeight = height.toFloat()
        camera.near = GameConfig.CAMERA_NEAR_PLANE
        camera.far = GameConfig.CAMERA_FAR_PLANE
        val yr = Math.toRadians(yaw.toDouble()).toFloat()
        val pr = Math.toRadians(pitch.toDouble()).toFloat()
        val horizontal = cameraDistance * cos(pr)
        camera.position.set(playerPosition.x + sin(yr) * horizontal,
            playerPosition.y + 1.25f + sin(pr) * cameraDistance,
            playerPosition.z + cos(yr) * horizontal)
        camera.lookAt(playerPosition.x, playerPosition.y + 0.95f, playerPosition.z)
        camera.up.set(Vector3.Y)
        camera.update()
    }

    private fun updateMovement(delta: Float) {
        val forwardInput = -joystickVector.y
        val strafeInput = joystickVector.x
        var forward = forwardInput
        var strafe = strafeInput
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) forward += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) forward -= 1f
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) strafe += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) strafe -= 1f

        val inputVector = Vector2(strafe, forward)
        if (inputVector.len2() > 1f) inputVector.nor()
        val yr = Math.toRadians(yaw.toDouble()).toFloat()
        val forwardX = -sin(yr)
        val forwardZ = -cos(yr)
        val rightX = cos(yr)
        val rightZ = -sin(yr)
        val speed = if (sprinting || Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT))
            GameConfig.PLAYER_RUN_SPEED else GameConfig.PLAYER_WALK_SPEED
        val dx = (rightX * inputVector.x + forwardX * inputVector.y) * speed * delta
        val dz = (rightZ * inputVector.x + forwardZ * inputVector.y) * speed * delta
        val nextX = playerPosition.x + dx
        val nextZ = playerPosition.z + dz
        if (!world.collides(nextX, playerPosition.z, 0.42f)) playerPosition.x = nextX
        if (!world.collides(playerPosition.x, nextZ, 0.42f)) playerPosition.z = nextZ

        if (jumpRequested && grounded) {
            verticalVelocity = 5.2f
            grounded = false
        }
        jumpRequested = false
        if (!grounded) {
            verticalVelocity -= 13f * delta
            playerPosition.y += verticalVelocity * delta
            if (playerPosition.y <= 0f) {
                playerPosition.y = 0f
                verticalVelocity = 0f
                grounded = true
            }
        }
        world.updateAround(playerPosition)
        syncPlayerModels()
    }

    override fun render(delta: Float) {
        val safeDelta = delta.coerceIn(0f, GameConfig.MAX_DELTA_SECONDS)
        updateMovement(safeDelta)
        weatherLabel = environmentCycle.update(safeDelta)
        val sky = environmentCycle.skyColor()
        Gdx.gl.glClearColor(sky.r, sky.g, sky.b, 1f)
        if (messageTimer > 0f) messageTimer -= safeDelta
        autosaveTimer += safeDelta
        if (autosaveTimer >= GameConfig.AUTOSAVE_INTERVAL_SECONDS) {
            autosaveTimer = 0f
            saveProgress()
        }
        updateCamera(Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        modelBatch.begin(camera)
        world.render(modelBatch, environment)
        actorInstances.forEach { modelBatch.render(it, environment) }
        playerInstances.forEach { modelBatch.render(it, environment) }
        modelBatch.end()
        drawHud()
    }

    private fun drawHud() {
        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        shapes.projectionMatrix.setToOrtho2D(0f, 0f, w, h)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.04f, 0.07f, 0.1f, 0.55f)
        shapes.circle(w * 0.14f, h * 0.19f, joystickRadius + 12f)
        shapes.color = Color(0.35f, 0.56f, 0.62f, 0.72f)
        shapes.circle(w * 0.14f + joystickVector.x * joystickRadius,
            h * 0.19f + joystickVector.y * joystickRadius, 29f)
        drawActionCircle(w * 0.86f, h * 0.2f)
        drawActionCircle(w * 0.86f, h * 0.42f)
        drawActionCircle(w * 0.86f, h * 0.64f)
        drawActionCircle(w * 0.86f, h * 0.84f)
        shapes.end()

        overlayBatch.projectionMatrix.setToOrtho2D(0f, 0f, w, h)
        overlayBatch.begin()
        font.data.setScale(0.9f)
        font.color = Color.WHITE
        font.draw(overlayBatch, "EXPLORE  •  ${weatherLabel}", 18f, h - 20f)
        font.draw(overlayBatch, "JUMP", w * 0.835f, h * 0.2f + 5f)
        font.draw(overlayBatch, "RUN", w * 0.842f, h * 0.42f + 5f)
        font.draw(overlayBatch, "USE", w * 0.842f, h * 0.64f + 5f)
        font.draw(overlayBatch, "WARD", w * 0.825f, h * 0.84f + 5f)
        font.draw(overlayBatch, "MANA ${mana.toInt()} / 100", w * 0.42f, 34f)
        if (messageTimer > 0f) font.draw(overlayBatch, statusMessage, w * 0.38f, h * 0.13f)
        font.draw(overlayBatch, "ESC / BACK - MENU", 18f, 28f)
        overlayBatch.end()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.08f, 0.12f, 0.18f, 0.8f)
        shapes.rect(w * 0.42f, 14f, 150f, 9f)
        shapes.color = Color(0.2f, 0.68f, 0.95f, 1f)
        shapes.rect(w * 0.42f, 14f, 150f * (mana / 100f), 9f)
        shapes.end()
    }

    private fun drawActionCircle(x: Float, y: Float) {
        shapes.color = Color(0.12f, 0.23f, 0.31f, 0.82f)
        shapes.circle(x, y, 52f)
    }

    override fun resize(width: Int, height: Int) = updateCamera(width, height)
    override fun hide() = dispose()

    override fun dispose() {
        if (disposed) return
        disposed = true
        saveProgress()
        audioManager.dispose()
        modelBatch.dispose()
        actorModels.forEach(Model::dispose)
        actorModels.clear()
        actorInstances.clear()
        spellModel?.dispose()
        spellModel = null
        spellInstance = null
        world.dispose()
        playerModels.forEach(Model::dispose)
        playerModels.clear()
        playerInstances.clear()
        overlayBatch.dispose()
        shapes.dispose()
        font.dispose()
    }
}

private class ChunkWorld {
    private data class Chunk(val instances: MutableList<ModelInstance>, val obstacles: MutableList<Pair<Vector2, Float>>)
    private val chunks = mutableMapOf<Long, Chunk>()
    private val models = mutableListOf<Model>()
    private val chunkSize = GameConfig.WORLD_CHUNK_SIZE
    private val viewDistance = GameConfig.WORLD_VIEW_DISTANCE_CHUNKS

    init {
        val builder = ModelBuilder()
        val usage = VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
        fun box(width: Float, height: Float, depth: Float, color: Color): Model =
            builder.createBox(width, height, depth, Material(ColorAttribute.createDiffuse(color)), usage)
        models += box(1f, 1f, 1f, Color(0.25f, 0.43f, 0.24f, 1f))
        models += box(0.42f, 1.65f, 0.42f, Color(0.32f, 0.19f, 0.11f, 1f))
        models += box(1.65f, 1.8f, 1.65f, Color(0.13f, 0.36f, 0.19f, 1f))
        models += box(0.9f, 0.72f, 0.8f, Color(0.38f, 0.4f, 0.42f, 1f))
    }

    fun updateAround(position: Vector3) {
        val cx = floor(position.x / chunkSize).toInt()
        val cz = floor(position.z / chunkSize).toInt()
        val required = mutableSetOf<Long>()
        for (x in cx - viewDistance..cx + viewDistance) for (z in cz - viewDistance..cz + viewDistance) {
            val k = key(x, z)
            required += k
            if (k !in chunks) chunks[k] = createChunk(x, z)
        }
        chunks.keys.retainAll(required)
    }

    private fun createChunk(cx: Int, cz: Int): Chunk {
        val instances = mutableListOf<ModelInstance>()
        val obstacles = mutableListOf<Pair<Vector2, Float>>()
        val ox = cx * chunkSize
        val oz = cz * chunkSize
        instances += ModelInstance(models[0]).apply {
            transform.setToScaling(chunkSize, 0.2f, chunkSize)
            transform.setTranslation(ox + chunkSize / 2f, -0.1f, oz + chunkSize / 2f)
        }
        val random = Random((cx.toLong() * 73428767L) xor (cz.toLong() * 912931L))
        repeat(11) {
            val x = ox + 2f + random.nextFloat() * (chunkSize - 4f)
            val z = oz + 2f + random.nextFloat() * (chunkSize - 4f)
            if (random.nextFloat() < 0.72f) {
                instances += ModelInstance(models[1]).apply { transform.setToTranslation(x, 0.82f, z) }
                instances += ModelInstance(models[2]).apply { transform.setToTranslation(x, 2.35f, z) }
                obstacles += Vector2(x, z) to 0.9f
            } else {
                instances += ModelInstance(models[3]).apply { transform.setToTranslation(x, 0.35f, z) }
                obstacles += Vector2(x, z) to 0.65f
            }
        }
        return Chunk(instances, obstacles)
    }

    fun collides(x: Float, z: Float, radius: Float): Boolean {
        for (chunk in chunks.values) for ((center, obstacleRadius) in chunk.obstacles) {
            val dx = x - center.x
            val dz = z - center.y
            val combined = radius + obstacleRadius
            if (dx * dx + dz * dz < combined * combined) return true
        }
        return false
    }

    fun interact(position: Vector3): String {
        var nearest = Float.MAX_VALUE
        for (chunk in chunks.values) for ((center, _) in chunk.obstacles) {
            nearest = minOf(nearest, Vector2(position.x, position.z).dst2(center))
        }
        return if (nearest < 16f) "You found a quiet place to explore." else "Nothing to interact with nearby."
    }

    fun render(batch: ModelBatch, environment: Environment) {
        chunks.values.forEach { chunk -> chunk.instances.forEach { batch.render(it, environment) } }
    }

    fun dispose() {
        chunks.clear()
        models.forEach(Model::dispose)
        models.clear()
    }

    private fun key(x: Int, z: Int): Long = (x.toLong() shl 32) xor (z.toLong() and 0xffffffffL)
}
