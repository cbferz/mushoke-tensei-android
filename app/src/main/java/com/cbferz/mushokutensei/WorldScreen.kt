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
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import java.util.Random
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Third-person exploration scene. World chunks are generated deterministically
 * around the player and discarded when they leave the configured view radius.
 */
internal class WorldScreen(private val game: MushokuGame) : ScreenAdapter() {
    private val modelBatch = ModelBatch()
    private val environment = Environment()
    private val camera = PerspectiveCamera(
        GameConfig.CAMERA_FIELD_OF_VIEW_DEGREES,
        Gdx.graphics.width.toFloat(),
        Gdx.graphics.height.toFloat()
    )
    private val world = ChunkWorld()
    private val playerPosition = Vector3(0f, 0f, 0f)
    private val playerModels = mutableListOf<Model>()
    private val playerInstances = mutableListOf<ModelInstance>()
    private val overlayBatch = SpriteBatch()
    private val font = BitmapFont()
    private var yaw = 35f
    private var pitch = 18f
    private var cameraDistance = GameConfig.CAMERA_FOLLOW_DISTANCE
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var dragging = false
    private val touchPoints = mutableMapOf<Int, Vector2>()
    private var disposed = false

    private val input = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            touchPoints[pointer] = Vector2(screenX.toFloat(), screenY.toFloat())
            lastTouchX = screenX.toFloat()
            lastTouchY = screenY.toFloat()
            dragging = true
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            touchPoints.remove(pointer)
            dragging = touchPoints.isNotEmpty()
            return true
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            if (touchPoints.size >= 2) {
                val points = touchPoints.values.toList()
                val before = points[0].dst(points[1])
                touchPoints[pointer]?.set(screenX.toFloat(), screenY.toFloat())
                val afterPoints = touchPoints.values.toList()
                val after = afterPoints[0].dst(afterPoints[1])
                cameraDistance = (cameraDistance + (before - after) * 0.018f).coerceIn(3.5f, 11f)
            } else if (dragging) {
                val dx = screenX - lastTouchX
                val dy = screenY - lastTouchY
                yaw = (yaw - dx * 0.28f) % 360f
                pitch = (pitch + dy * 0.18f).coerceIn(8f, 55f)
                lastTouchX = screenX.toFloat()
                lastTouchY = screenY.toFloat()
                touchPoints[pointer]?.set(screenX.toFloat(), screenY.toFloat())
            }
            return true
        }

        override fun scrolled(amountX: Float, amountY: Float): Boolean {
            cameraDistance = (cameraDistance + amountY * 0.7f).coerceIn(3.5f, 11f)
            return true
        }

        override fun keyDown(keycode: Int): Boolean {
            if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
                game.returnToMenu()
                return true
            }
            return false
        }
    }

    override fun show() {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glClearColor(0.48f, 0.68f, 0.82f, 1f)
        environment.set(ColorAttribute(ColorAttribute.AmbientLight, 0.72f, 0.74f, 0.78f, 1f))
        environment.add(
            DirectionalLight().set(0.9f, 0.86f, 0.78f, -1f, -0.8f, -0.25f)
        )
        createPlayer()
        world.updateAround(playerPosition)
        updateCamera(Gdx.graphics.width, Gdx.graphics.height)
        Gdx.input.inputProcessor = input
    }

    private fun createPlayer() {
        val builder = ModelBuilder()
        val attributes = VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
        val robe = builder.createBox(
            0.72f, 1.12f, 0.42f,
            Material(ColorAttribute.createDiffuse(Color(0.18f, 0.27f, 0.62f, 1f))),
            attributes
        )
        val head = builder.createBox(
            0.4f, 0.4f, 0.4f,
            Material(ColorAttribute.createDiffuse(Color(0.82f, 0.68f, 0.55f, 1f))),
            attributes
        )
        playerModels += listOf(robe, head)
        playerInstances += ModelInstance(robe).apply {
            transform.setToTranslation(playerPosition.x, 0.78f, playerPosition.z)
        }
        playerInstances += ModelInstance(head).apply {
            transform.setToTranslation(playerPosition.x, 1.55f, playerPosition.z)
        }
    }

    private fun updateCamera(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        camera.viewportWidth = width.toFloat()
        camera.viewportHeight = height.toFloat()
        camera.near = GameConfig.CAMERA_NEAR_PLANE
        camera.far = GameConfig.CAMERA_FAR_PLANE
        val yawRadians = Math.toRadians(yaw.toDouble()).toFloat()
        val pitchRadians = Math.toRadians(pitch.toDouble()).toFloat()
        val horizontal = cameraDistance * cos(pitchRadians)
        camera.position.set(
            playerPosition.x + sin(yawRadians) * horizontal,
            playerPosition.y + 1.25f + sin(pitchRadians) * cameraDistance,
            playerPosition.z + cos(yawRadians) * horizontal
        )
        camera.lookAt(playerPosition.x, playerPosition.y + 0.95f, playerPosition.z)
        camera.up.set(Vector3.Y)
        camera.update()
    }

    override fun render(delta: Float) {
        val safeDelta = delta.coerceAtMost(GameConfig.MAX_DELTA_SECONDS)
        // The fixed-step accumulator is introduced with character movement in milestone 5.
        if (safeDelta < 0f) return

        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        updateCamera(Gdx.graphics.width, Gdx.graphics.height)

        modelBatch.begin(camera)
        world.render(modelBatch, environment)
        playerInstances.forEach { modelBatch.render(it, environment) }
        modelBatch.end()

        overlayBatch.projectionMatrix.setToOrtho2D(
            0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat()
        )
        overlayBatch.begin()
        font.data.setScale(0.9f)
        font.color = Color.WHITE
        font.draw(overlayBatch, "DRAG TO ORBIT - PINCH TO ZOOM", 18f, Gdx.graphics.height - 20f)
        font.draw(overlayBatch, "ESC / BACK - MENU", 18f, 28f)
        overlayBatch.end()
    }

    override fun resize(width: Int, height: Int) = updateCamera(width, height)

    override fun hide() = dispose()

    override fun dispose() {
        if (disposed) return
        disposed = true
        modelBatch.dispose()
        world.dispose()
        playerModels.forEach(Model::dispose)
        playerModels.clear()
        playerInstances.clear()
        overlayBatch.dispose()
        font.dispose()
    }
}

private class ChunkWorld {
    private data class Chunk(val instances: MutableList<ModelInstance>)

    private val chunks = mutableMapOf<Long, Chunk>()
    private val models = mutableListOf<Model>()
    private val chunkSize = GameConfig.WORLD_CHUNK_SIZE
    private val viewDistance = GameConfig.WORLD_VIEW_DISTANCE_CHUNKS

    init {
        val builder = ModelBuilder()
        val usage = VertexAttributes.Usage.Position or VertexAttributes.Usage.Normal
        fun box(width: Float, height: Float, depth: Float, color: Color): Model =
            builder.createBox(
                width, height, depth,
                Material(ColorAttribute.createDiffuse(color)),
                usage
            )

        models += box(1f, 1f, 1f, Color(0.25f, 0.43f, 0.24f, 1f)) // ground
        models += box(0.42f, 1.65f, 0.42f, Color(0.32f, 0.19f, 0.11f, 1f)) // trunk
        models += box(1.65f, 1.8f, 1.65f, Color(0.13f, 0.36f, 0.19f, 1f)) // canopy
        models += box(0.9f, 0.72f, 0.8f, Color(0.38f, 0.4f, 0.42f, 1f)) // rock
    }

    fun updateAround(position: Vector3) {
        val centerX = floor(position.x / chunkSize).toInt()
        val centerZ = floor(position.z / chunkSize).toInt()
        val required = mutableSetOf<Long>()

        for (x in centerX - viewDistance..centerX + viewDistance) {
            for (z in centerZ - viewDistance..centerZ + viewDistance) {
                val key = key(x, z)
                required += key
                if (key !in chunks) chunks[key] = createChunk(x, z)
            }
        }
        val iterator = chunks.keys.iterator()
        while (iterator.hasNext()) {
            if (iterator.next() !in required) iterator.remove()
        }
    }

    private fun createChunk(chunkX: Int, chunkZ: Int): Chunk {
        val instances = mutableListOf<ModelInstance>()
        val originX = chunkX * chunkSize
        val originZ = chunkZ * chunkSize
        val ground = ModelInstance(models[0]).apply {
            transform.setToScaling(chunkSize, 0.2f, chunkSize)
            transform.setTranslation(originX + chunkSize / 2f, -0.1f, originZ + chunkSize / 2f)
        }
        instances += ground

        val seed = (chunkX.toLong() * 73428767L) xor (chunkZ.toLong() * 912931L)
        val random = Random(seed)
        repeat(11) {
            val x = originX + 2f + random.nextFloat() * (chunkSize - 4f)
            val z = originZ + 2f + random.nextFloat() * (chunkSize - 4f)
            if (random.nextFloat() < 0.72f) {
                instances += ModelInstance(models[1]).apply {
                    transform.setToTranslation(x, 0.82f, z)
                }
                instances += ModelInstance(models[2]).apply {
                    transform.setToTranslation(x, 2.35f, z)
                }
            } else {
                instances += ModelInstance(models[3]).apply {
                    transform.setToTranslation(x, 0.35f, z)
                }
            }
        }
        return Chunk(instances)
    }

    fun render(batch: ModelBatch, environment: Environment) {
        chunks.values.forEach { chunk ->
            chunk.instances.forEach { batch.render(it, environment) }
        }
    }

    fun dispose() {
        chunks.clear()
        models.forEach(Model::dispose)
        models.clear()
    }

    private fun key(x: Int, z: Int): Long =
        (x.toLong() shl 32) xor (z.toLong() and 0xffffffffL)
}
