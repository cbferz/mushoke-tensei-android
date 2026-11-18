package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute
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
import com.badlogic.gdx.math.collision.BoundingBox
import net.mgsx.gltf.loaders.glb.GLBLoader
import net.mgsx.gltf.scene3d.scene.Scene
import net.mgsx.gltf.scene3d.scene.SceneAsset
import com.badlogic.gdx.math.Vector3
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Offline third-person fantasy RPG. Geometry is generated locally at startup. */
internal class WorldScreen(private val game: MushokuGame) : ScreenAdapter() {
    private val models = ModelBatch()
    private val env = Environment()
    private val sun = DirectionalLight()
    private val camera = PerspectiveCamera(67f, 1f, 1f)
    private val builder = ModelBuilder()
    private val usage = VertexAttributes.Usage.Position.toLong() or
        VertexAttributes.Usage.Normal.toLong() or VertexAttributes.Usage.TextureCoordinates.toLong()
    private val terrain = Terrain(builder, usage)
    private val audio = AudioManager()
    private val hud = SpriteBatch()
    private val shapes = ShapeRenderer()
    private val font = BitmapFont()
    private val saved = LocalSave.load()
    private val player = Vector3(saved.playerX, 0f, saved.playerZ)
    private val playerModels = mutableListOf<Model>()
    private val playerParts = mutableListOf<ModelInstance>()
    private val propsModels = mutableListOf<Model>()
    private val props = mutableListOf<ModelInstance>()
    private data class LoadedCharacter(val asset: SceneAsset, val scene: Scene)
    private data class LoadedEnvironment(
        val asset: SceneAsset,
        val prototype: Scene,
        val instances: MutableList<Scene> = mutableListOf()
    )
    private val animeCharacters = linkedMapOf<String, LoadedCharacter>()
    private val environmentAssets = linkedMapOf<String, LoadedEnvironment>()
    private val characterFiles = listOf(
        Triple("Rudeus Greyrat", "characters/rudeus.glb", Vector3(-5f, 0f, -3.5f)),
        Triple("Roxy Migurdia", "characters/roxy.glb", Vector3(5f, 0f, 1f)),
        Triple("Sylphiette", "characters/sylphie.glb", Vector3(11f, 0f, 4f)),
        Triple("Eris Boreas Greyrat", "characters/eris.glb", Vector3(8f, 0f, 8f))
    )
    private val crystals = listOf(Vector2(3f,-5f), Vector2(13f,2f), Vector2(-9f,8f), Vector2(-15f,-8f), Vector2(19f,-12f), Vector2(1f,17f))
    private val moonflowers = listOf(Vector2(-17f,5f), Vector2(18f,13f), Vector2(-22f,-18f))
    private val runestones = listOf(Vector2(23f,-5f), Vector2(-25f,15f), Vector2(7f,24f))
    private val chests = listOf(Vector2(-17f,-15f), Vector2(20f,20f), Vector2(-26f,-2f))
    private val collectedFlowers = mutableSetOf<Int>().apply { addAll(0 until saved.herbsCollected.coerceIn(0,3)) }
    private val collectedRunes = mutableSetOf<Int>().apply { addAll(0 until saved.runesCollected.coerceIn(0,3)) }
    private val openedChests = mutableSetOf<Int>().apply { for(i in 0..2) if((saved.openedChests and (1 shl i)) != 0) add(i) }
    private var herbQuest = saved.herbQuestStage.coerceIn(0,2)
    private var runeQuest = saved.runeQuestStage.coerceIn(0,2)
    private var staticPropCount = 0
    private val collected = mutableSetOf<Int>().apply { addAll(0 until saved.collectedSeeds.coerceIn(0,6)) }
    private var mana = saved.mana.coerceIn(0f,100f)
    private var quest = saved.questStage.coerceIn(0,2)
    private var health = saved.health
    private var potionCount = saved.potions
    private var xp = saved.experience
    private var level = saved.level
    private var yaw = 35f
    private var pitch = 18f
    private var cameraDistance = 7f
    private val stick = Vector2()
    private val stickCenter = Vector2()
    private var stickRadius = 64f
    private var lookSensitivity = 0.24f
    private var movePointer = -1
    private var lookPointer = -1
    private var runPointer = -1
    private var lastX = 0f
    private var lastY = 0f
    private var running = false
    private var jumpRequested = false
    private var grounded = true
    private var verticalSpeed = 0f
    private var walkClock = 0f
    private var wardTime = 0f
    private var pulseTime = 0f
    private var spellCooldown = 0f
    private var autosave = 0f
    private var dayClock = saved.dayClock
    private var notice = "Welcome to Aether Valley"
    private var noticeTime = 5f
    private var dialogueText = ""
    private var dialogueSpeaker = ""
    private var dialogueVisible = false
    private val dialogueSteps = mutableMapOf<String, Int>()
    private var questVisible = true
    private var inventoryVisible = false
    private var mapVisible = false
    private var disposed = false
    private val activePointers = mutableSetOf<Int>()

    private val input = object : InputAdapter() {
        override fun touchDown(sx: Int, sy: Int, pointer: Int, button: Int): Boolean {
            val x = sx.toFloat()
            val y = Gdx.graphics.height - sy.toFloat()
            val w = Gdx.graphics.width.toFloat()
            val h = Gdx.graphics.height.toFloat()
            activePointers.add(pointer)
            stickRadius = (minOf(w, h) * 0.105f).coerceIn(44f, 78f)
            when {
                x < w * 0.43f && y < h * 0.66f && movePointer == -1 -> {
                    movePointer = pointer
                    // Dynamic joystick: place its base exactly where the player touches.
                    stickCenter.set(
                        x.coerceIn(stickRadius + 8f, w * 0.43f - stickRadius),
                        y.coerceIn(stickRadius + 8f, h * 0.66f - stickRadius)
                    )
                    updateStick(x, y)
                }
                hit(x, y, .87f, .18f) -> jumpRequested = true
                hit(x, y, .87f, .39f) -> { running = true; runPointer = pointer }
                hit(x, y, .87f, .60f) -> interact()
                hit(x, y, .87f, .81f) -> castWard()
                hit(x, y, .72f, .81f) -> castPulse()
                hit(x, y, .57f, .81f) -> usePotion()
                hit(x, y, .96f, .94f) -> questVisible = !questVisible
                hit(x, y, .84f, .94f) -> inventoryVisible = !inventoryVisible
                hit(x, y, .72f, .94f) -> mapVisible = !mapVisible
                x > w * .46f && y > h * .29f -> {
                    lookPointer = pointer
                    lastX = x
                    lastY = y
                }
                else -> return false
            }
            return true
        }

        override fun touchDragged(sx: Int, sy: Int, pointer: Int): Boolean {
            val x = sx.toFloat()
            val y = Gdx.graphics.height - sy.toFloat()
            if (pointer == movePointer) updateStick(x, y)
            if (pointer == lookPointer) {
                val w = Gdx.graphics.width.toFloat().coerceAtLeast(1f)
                val h = Gdx.graphics.height.toFloat().coerceAtLeast(1f)
                yaw = (yaw - (x - lastX) * lookSensitivity * (1080f / w).coerceIn(.65f, 1.5f)) % 360f
                pitch = (pitch + (y - lastY) * .13f * (1920f / h).coerceIn(.65f, 1.5f)).coerceIn(12f, 44f)
                lastX = x
                lastY = y
            }
            return true
        }

        override fun touchUp(sx: Int, sy: Int, pointer: Int, button: Int): Boolean {
            activePointers.remove(pointer)
            if (pointer == movePointer) {
                movePointer = -1
                stick.setZero()
            }
            if (pointer == lookPointer) lookPointer = -1
            if (pointer == runPointer) {
                runPointer = -1
                running = false
            }
            return true
        }

        override fun keyDown(key: Int): Boolean {
            when (key) {
                Input.Keys.ESCAPE, Input.Keys.BACK -> { saveGame(); game.returnToMenu(); return true }
                Input.Keys.SPACE -> jumpRequested = true
                Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT -> running = true
                Input.Keys.E -> interact()
                Input.Keys.Q -> castWard()
                Input.Keys.F -> castPulse()
                Input.Keys.I -> inventoryVisible = !inventoryVisible
                Input.Keys.J -> questVisible = !questVisible
            }
            return false
        }

        override fun keyUp(key: Int): Boolean {
            if (key == Input.Keys.SHIFT_LEFT || key == Input.Keys.SHIFT_RIGHT) running = false
            return false
        }

        override fun scrolled(x: Float, y: Float): Boolean {
            cameraDistance = (cameraDistance + y * .55f).coerceIn(3.5f, 10f)
            return true
        }
    }

    override fun show() {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        env.set(ColorAttribute(ColorAttribute.AmbientLight,Color(.5f,.56f,.64f,1f)))
        env.add(sun.set(1f,.92f,.78f,-.5f,-.8f,-.25f))
        terrain.loadTextures()
        audio.startAmbient()
        buildPlayer()
        buildVillage()
        loadLicensedCharacterAssets()
        loadEnvironmentAssets()
        terrain.update(player)
        Gdx.input.inputProcessor=input
        resize(Gdx.graphics.width,Gdx.graphics.height)
    }

    /** Loads only locally bundled, authorized GLB character assets. Missing files are harmless. */
    private fun loadLicensedCharacterAssets() {
        characterFiles.forEach { (name, path, position) ->
            val file = Gdx.files.internal(path)
            if (!file.exists()) return@forEach
            try {
                val asset = GLBLoader().load(file)
                val scene = Scene(asset.scene)
                val bounds = BoundingBox()
                scene.modelInstance.calculateBoundingBox(bounds)
                val modelHeight = bounds.getHeight()
                val scale = if (modelHeight > 0.001f) 1.8f / modelHeight else 1f
                scene.modelInstance.transform.setToScaling(scale, scale, scale)
                scene.modelInstance.transform.setTranslation(position)
                scene.animationController?.let { controller ->
                    if (scene.modelInstance.animations.size > 0) {
                        controller.setAnimation(scene.modelInstance.animations.first().id, -1)
                    }
                }
                animeCharacters[name] = LoadedCharacter(asset, scene)
                notify("$name joined the valley.")
            } catch (error: Exception) {
                Gdx.app.error("AetherValley", "Could not load $path", error)
                Gdx.app.log("AetherValley", "Keeping built-in NPC fallback for $name")
            }
        }
    }


    /** Loads CC0 environment models and scatters them as reusable world instances. */
    private fun loadEnvironmentAssets() {
        val definitions = listOf(
            Triple("oak", "models/tree-oak.glb", 5.0f),
            Triple("pine", "models/tree-pine.glb", 5.4f),
            Triple("detailedTree", "models/tree-detailed.glb", 5.2f),
            Triple("autumnTree", "models/tree-fall.glb", 4.8f),
            Triple("bush", "models/bush.glb", 1.8f),
            Triple("largeBush", "models/bush-large.glb", 2.2f),
            Triple("grass", "models/grass-large.glb", 1.1f),
            Triple("rockA", "models/rock-a.glb", 1.5f),
            Triple("rockB", "models/rock-b.glb", 1.3f),
            Triple("rockC", "models/rock-c.glb", 1.2f),
            Triple("mushrooms", "models/mushrooms.glb", 1.1f),
            Triple("purpleFlower", "models/flower-purple.glb", .8f),
            Triple("yellowFlower", "models/flower-yellow.glb", .8f),
            Triple("campfire", "models/campfire.glb", 1.2f),
            Triple("woodStack", "models/wood-stack.glb", 1.2f),
            Triple("deadPine", "models/pine-dead.glb", 4.6f),
            Triple("crypt", "models/crypt.glb", 1.7f),
            Triple("lantern", "models/lantern.glb", 1.4f),
            Triple("castleTower", "models/castle-tower.glb", 2.8f),
            Triple("castleGate", "models/castle-gate.glb", 1.8f)
        )
        definitions.forEach { (key, path, targetHeight) ->
            val file = Gdx.files.internal(path)
            if (!file.exists()) return@forEach
            try {
                val asset = GLBLoader().load(file)
                val prototype = Scene(asset.scene)
                val bounds = BoundingBox()
                prototype.modelInstance.calculateBoundingBox(bounds)
                val sourceHeight = bounds.getHeight().coerceAtLeast(.01f)
                environmentAssets[key] = LoadedEnvironment(asset, prototype)
                Gdx.app.log("AetherValley", "Loaded world model $key (height=$sourceHeight)")
            } catch (error: Exception) {
                Gdx.app.error("AetherValley", "Could not load world model $path", error)
            }
        }

        val random = Random(20261118L)
        fun scatter(key: String, count: Int, minRadius: Float, maxRadius: Float, targetHeight: Float) {
            val loaded = environmentAssets[key] ?: return
            repeat(count) {
                var x: Float
                var z: Float
                var attempts = 0
                do {
                    val angle = random.nextFloat() * 6.2831855f
                    val radius = minRadius + random.nextFloat() * (maxRadius - minRadius)
                    x = cos(angle) * radius
                    z = sin(angle) * radius
                    attempts++
                } while (attempts < 18 && abs(x) < 18f && abs(z) < 18f)
                val instance = Scene(loaded.asset.scene)
                val bounds = BoundingBox()
                instance.modelInstance.calculateBoundingBox(bounds)
                val sourceHeight = bounds.getHeight().coerceAtLeast(.01f)
                val scale = targetHeight / sourceHeight * (.82f + random.nextFloat() * .36f)
                instance.modelInstance.transform.setToScaling(scale, scale, scale)
                instance.modelInstance.transform.rotate(Vector3.Y, random.nextFloat() * 360f)
                instance.modelInstance.transform.setTranslation(x, 0f, z)
                loaded.instances.add(instance)
            }
        }

        // Dense but walkable forest belt; the village center remains unobstructed.
        scatter("oak", 15, 22f, 54f, 5f)
        scatter("pine", 17, 22f, 58f, 5.4f)
        scatter("detailedTree", 10, 24f, 48f, 5.2f)
        scatter("autumnTree", 7, 28f, 56f, 4.8f)
        scatter("bush", 22, 18f, 43f, 1.8f)
        scatter("largeBush", 13, 20f, 48f, 2.2f)
        scatter("grass", 36, 17f, 42f, 1.1f)
        scatter("rockA", 12, 20f, 52f, 1.5f)
        scatter("rockB", 10, 22f, 50f, 1.3f)
        scatter("rockC", 9, 18f, 44f, 1.2f)
        scatter("mushrooms", 10, 20f, 42f, 1.1f)
        scatter("purpleFlower", 14, 17f, 39f, .8f)
        scatter("yellowFlower", 14, 17f, 39f, .8f)
        scatter("deadPine", 5, 38f, 58f, 4.6f)

        fun place(key: String, x: Float, z: Float, targetHeight: Float, yawDegrees: Float = 0f) {
            val loaded = environmentAssets[key] ?: return
            val instance = Scene(loaded.asset.scene)
            val bounds = BoundingBox()
            instance.modelInstance.calculateBoundingBox(bounds)
            val scale = targetHeight / bounds.getHeight().coerceAtLeast(.01f)
            instance.modelInstance.transform.setToScaling(scale, scale, scale)
            instance.modelInstance.transform.rotate(Vector3.Y, yawDegrees)
            instance.modelInstance.transform.setTranslation(x, 0f, z)
            loaded.instances.add(instance)
        }
        place("crypt", -36f, 34f, 7f)
        place("castleTower", 43f, -31f, 11f)
        place("castleGate", 38f, -31f, 5f)
        place("campfire", -25f, 28f, 1.2f)
        place("woodStack", -27f, 27f, 1.4f)
        place("lantern", -24f, 28f, 2.4f)
        Gdx.app.log("AetherValley", "Environment instances: ${environmentAssets.values.sumOf { it.instances.size }}")
    }

    private fun makeBox(w:Float,h:Float,d:Float,c:Color):Model =
        builder.createBox(w,h,d,Material(ColorAttribute.createDiffuse(c)),usage)
    private fun makeSphere(s:Float,c:Color):Model =
        builder.createSphere(s,s,s,14,14,Material(ColorAttribute.createDiffuse(c)),usage)

    private fun buildPlayer() {
        val body=makeBox(.72f,1.12f,.42f,Color(.16f,.24f,.52f,1f))
        val head=makeSphere(.42f,Color(.8f,.66f,.52f,1f))
        val cape=makeBox(.82f,.92f,.12f,Color(.34f,.12f,.23f,1f))
        val arm=makeBox(.2f,.72f,.22f,Color(.2f,.3f,.58f,1f))
        val otherArm=makeBox(.2f,.72f,.22f,Color(.2f,.3f,.58f,1f))
        val leg=makeBox(.25f,.72f,.28f,Color(.12f,.16f,.28f,1f))
        val otherLeg=makeBox(.25f,.72f,.28f,Color(.12f,.16f,.28f,1f))
        val boots=makeBox(.3f,.2f,.38f,Color(.18f,.12f,.1f,1f))
        val hair=makeSphere(.44f,Color(.22f,.14f,.1f,1f))
        val belt=makeBox(.76f,.12f,.46f,Color(.55f,.36f,.16f,1f))
        val pack=makeBox(.38f,.5f,.24f,Color(.45f,.25f,.14f,1f))
        playerModels.addAll(listOf(body,head,cape,arm,otherArm,leg,otherLeg,boots,hair,belt,pack))
        playerParts.add(ModelInstance(body)); playerParts.add(ModelInstance(head))
        playerParts.add(ModelInstance(cape)); playerParts.add(ModelInstance(arm))
        playerParts.add(ModelInstance(otherArm)); playerParts.add(ModelInstance(leg))
        playerParts.add(ModelInstance(otherLeg)); playerParts.add(ModelInstance(boots))
        playerParts.add(ModelInstance(hair)); playerParts.add(ModelInstance(belt))
        playerParts.add(ModelInstance(pack))
        syncPlayer()
    }

    private fun buildVillage() {
        val guide=makeBox(.65f,1.05f,.42f,Color(.64f,.43f,.22f,1f))
        val guideHead=makeSphere(.38f,Color(.82f,.68f,.52f,1f))
        val wall=makeBox(4f,2.6f,3.5f,Color(.58f,.43f,.31f,1f))
        val roof=makeBox(4.6f,.35f,4.1f,Color(.25f,.16f,.18f,1f))
        val shrine=makeBox(1.6f,2.2f,1.2f,Color(.28f,.38f,.52f,1f))
        val crystal=makeSphere(.38f,Color(.25f,.86f,1f,1f))
        val lantern=makeSphere(.18f,Color(1f,.72f,.28f,1f))
        val herb=makeSphere(.34f,Color(.32f,.88f,.42f,1f))
        val rune=makeBox(.48f,.7f,.18f,Color(.62f,.32f,.92f,1f))
        val chest=makeBox(.9f,.62f,.62f,Color(.48f,.25f,.09f,1f))
        val post=makeBox(.22f,1.1f,.22f,Color(.34f,.2f,.12f,1f))
        val roofDetail=makeBox(4.2f,.16f,.18f,Color(.17f,.11f,.13f,1f))
        val well=makeSphere(.72f,Color(.38f,.42f,.46f,1f))
        val fire=makeSphere(.38f,Color(1f,.38f,.08f,1f))
        val sign=makeBox(.9f,.55f,.12f,Color(.36f,.22f,.12f,1f))
        propsModels.addAll(listOf(guide,guideHead,wall,roof,shrine,crystal,lantern,herb,rune,chest,post,roofDetail,well,fire,sign))
        props.add(ModelInstance(wall).apply{transform.setToTranslation(8f,1.3f,8f)})
        props.add(ModelInstance(roof).apply{transform.setToTranslation(8f,2.85f,8f)})
        props.add(ModelInstance(wall).apply{transform.setToTranslation(-8f,1.3f,10f)})
        props.add(ModelInstance(roof).apply{transform.setToTranslation(-8f,2.85f,10f)})
        props.add(ModelInstance(shrine).apply{transform.setToTranslation(0f,1.1f,-11f)})
        props.add(ModelInstance(guide).apply{transform.setToTranslation(5f,.7f,1f)})
        props.add(ModelInstance(guideHead).apply{transform.setToTranslation(5f,1.43f,1f)})
        repeat(4){i->props.add(ModelInstance(lantern).apply{transform.setToTranslation(6f+i*1.25f,1.6f,5f)})}
        // A lived-in village with fences, a well, market details and extra cottages.
        repeat(9){i->
            props.add(ModelInstance(post).apply{transform.setToTranslation(-11f+i*1.15f,.55f,5.5f)})
            if(i<8) props.add(ModelInstance(roofDetail).apply{transform.setToTranslation(-10.4f+i*1.15f,.65f,5.5f)})
        }
        props.add(ModelInstance(well).apply{transform.setToTranslation(-3.5f,.45f,5f)})
        props.add(ModelInstance(fire).apply{transform.setToTranslation(2.8f,.28f,5.2f)})
        props.add(ModelInstance(sign).apply{transform.setToTranslation(3.7f,1.2f,3.5f)})
        listOf(Vector3(-14f,1.15f,-2f),Vector3(14f,1.15f,11f)).forEach { p ->
            props.add(ModelInstance(wall).apply{transform.setToTranslation(p.x,p.y,p.z)})
            props.add(ModelInstance(roof).apply{transform.setToTranslation(p.x,2.7f,p.z)})
            props.add(ModelInstance(roofDetail).apply{transform.setToTranslation(p.x,1.6f,p.z-1.78f)})
        }
        repeat(4){i->props.add(ModelInstance(post).apply{transform.setToTranslation(17f,1.2f+i*1.05f,-7f)})}
        props.add(ModelInstance(sign).apply{transform.setToTranslation(17f,4.1f,-7f)})
        props.add(ModelInstance(guide).apply{transform.setToTranslation(-5f,.7f,0f)})
        props.add(ModelInstance(guideHead).apply{transform.setToTranslation(-5f,1.43f,0f)})
        props.add(ModelInstance(guide).apply{transform.setToTranslation(11f,.7f,4f)})
        props.add(ModelInstance(guideHead).apply{transform.setToTranslation(11f,1.43f,4f)})
        // Landmark trail: timber bridge, old stone circle, windmill and a glowing portal.
        val bridgeDeck=makeBox(5.2f,.22f,2.8f,Color(.42f,.28f,.16f,1f))
        val stone=makeBox(.8f,1.4f,.8f,Color(.36f,.4f,.46f,1f))
        val portal=makeSphere(2.4f,Color(.12f,.52f,.76f,1f))
        val blade=makeBox(.22f,3.8f,.22f,Color(.76f,.68f,.48f,1f))
        val mill=makeBox(2.2f,4.6f,2.2f,Color(.54f,.37f,.24f,1f))
        playerModels.addAll(listOf(bridgeDeck,stone,portal,blade,mill))
        props.add(ModelInstance(bridgeDeck).apply{transform.setToTranslation(0f,.35f,-20f)})
        repeat(4){i->props.add(ModelInstance(stone).apply{transform.setToTranslation(-2.3f+i*1.55f,.7f,-20f)})}
        props.add(ModelInstance(mill).apply{transform.setToTranslation(24f,2.3f,8f)})
        repeat(4){i->props.add(ModelInstance(blade).apply{
            transform.setToTranslation(24f,5.2f,6.8f)
            transform.rotate(Vector3.Z,i*90f)
        })}
        props.add(ModelInstance(portal).apply{transform.setToScaling(.72f,1.25f,.18f);transform.setToTranslation(0f,1.4f,-27f)})
        // A ring of standing stones marks an optional discovery site.
        repeat(7){i->
            val a=i*6.28318f/7f
            props.add(ModelInstance(stone).apply{transform.setToScaling(.55f,1.2f,.55f);transform.setToTranslation(-22f+cos(a)*3.4f,.8f,22f+sin(a)*3.4f)})
        }
        staticPropCount=props.size
        rebuildCrystals()
    }

    private fun rebuildCrystals() {
        while(props.size>staticPropCount) props.removeAt(props.lastIndex)
        val crystal=propsModels.getOrNull(5) ?: return
        crystals.forEachIndexed { i,p ->
            if(i !in collected) props.add(ModelInstance(crystal).apply{
                transform.setToTranslation(p.x,.48f+(i%2)*.2f,p.y)
            })
        }
        val herb=propsModels[7]; val rune=propsModels[8]; val chest=propsModels[9]
        moonflowers.forEachIndexed { i,p -> if(i !in collectedFlowers) props.add(ModelInstance(herb).apply { transform.setToTranslation(p.x,.42f,p.y) }) }
        runestones.forEachIndexed { i,p -> if(i !in collectedRunes) props.add(ModelInstance(rune).apply { transform.setToTranslation(p.x,.48f,p.y) }) }
        chests.forEachIndexed { i,p -> if(i !in openedChests) props.add(ModelInstance(chest).apply { transform.setToTranslation(p.x,.36f,p.y) }) }
    }

    private fun syncPlayer() {
        if(playerParts.size<11)return
        val stride=sin(walkClock)*.22f
        playerParts[0].transform.setToTranslation(player.x,.76f+player.y,player.z)
        playerParts[1].transform.setToTranslation(player.x,1.55f+player.y,player.z)
        playerParts[2].transform.setToTranslation(player.x,.9f+player.y,player.z+.27f)
        playerParts[3].transform.setToTranslation(player.x+.48f,.86f+player.y,player.z)
        playerParts[3].transform.rotate(Vector3.X,stride*55f)
        playerParts[4].transform.setToTranslation(player.x-.48f,.86f+player.y,player.z)
        playerParts[4].transform.rotate(Vector3.X,-stride*55f)
        playerParts[5].transform.setToTranslation(player.x-.2f,.24f+player.y,player.z)
        playerParts[5].transform.rotate(Vector3.X,-stride*45f)
        playerParts[6].transform.setToTranslation(player.x+.2f,.24f+player.y,player.z)
        playerParts[6].transform.rotate(Vector3.X,stride*45f)
        playerParts[7].transform.setToTranslation(player.x,.08f+player.y,player.z)
        playerParts[8].transform.setToTranslation(player.x,1.76f+player.y,player.z-.03f)
        playerParts[9].transform.setToTranslation(player.x,.38f+player.y,player.z)
        playerParts[10].transform.setToTranslation(player.x,.98f+player.y,player.z+.42f)
    }

    private fun updateStick(x: Float, y: Float) {
        stick.set(x - stickCenter.x, y - stickCenter.y)
        if (stick.len2() > stickRadius * stickRadius) stick.setLength(stickRadius)
        stick.scl(1f / stickRadius)
    }

    private fun hit(x: Float, y: Float, nx: Float, ny: Float): Boolean {
        val dx = x - Gdx.graphics.width * nx
        val dy = y - Gdx.graphics.height * ny
        val radius = (minOf(Gdx.graphics.width, Gdx.graphics.height) * .062f).coerceIn(38f, 66f)
        return dx * dx + dy * dy <= radius * radius
    }

    private fun updateCamera(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        camera.viewportWidth = w.toFloat()
        camera.viewportHeight = h.toFloat()
        camera.near = .1f
        camera.far = 220f
        camera.fieldOfView = 64f
        val yr = Math.toRadians(yaw.toDouble()).toFloat()
        val pr = Math.toRadians(pitch.toDouble()).toFloat()
        val horizontal = cameraDistance * cos(pr)
        val desired = Vector3(
            player.x + sin(yr) * horizontal,
            player.y + 1.35f + sin(pr) * cameraDistance,
            player.z + cos(yr) * horizontal
        )
        if (camera.position.isZero) camera.position.set(desired)
        else {
            val blend = (Gdx.graphics.deltaTime * 9f).coerceIn(.06f, 1f)
            camera.position.lerp(desired, blend)
        }
        camera.lookAt(player.x, player.y + 1.05f, player.z)
        camera.up.set(Vector3.Y)
        camera.update()
    }

    private fun move(dt:Float) {
        var f=-stick.y; var s=stick.x
        if(Gdx.input.isKeyPressed(Input.Keys.W)||Gdx.input.isKeyPressed(Input.Keys.UP))f+=1f
        if(Gdx.input.isKeyPressed(Input.Keys.S)||Gdx.input.isKeyPressed(Input.Keys.DOWN))f-=1f
        if(Gdx.input.isKeyPressed(Input.Keys.D)||Gdx.input.isKeyPressed(Input.Keys.RIGHT))s+=1f
        if(Gdx.input.isKeyPressed(Input.Keys.A)||Gdx.input.isKeyPressed(Input.Keys.LEFT))s-=1f
        val v=Vector2(s,f); if(v.len2()>1f)v.nor()
        if(v.len2()>.01f)walkClock+=dt*(if(running)13f else 8f) else walkClock*=.88f
        val a=Math.toRadians(yaw.toDouble()).toFloat()
        val speed=if(running)5.5f else 3.25f
        val dx=(cos(a)*v.x-sin(a)*v.y)*speed*dt
        val dz=(-sin(a)*v.x-cos(a)*v.y)*speed*dt
        val nx=player.x+dx; val nz=player.z+dz
        if(!terrain.blocked(nx,player.z,.42f))player.x=nx
        if(!terrain.blocked(player.x,nz,.42f))player.z=nz
        if(jumpRequested&&grounded){verticalSpeed=5.1f;grounded=false}
        jumpRequested=false
        if(!grounded){
            verticalSpeed-=13f*dt;player.y+=verticalSpeed*dt
            if(player.y<=0f){player.y=0f;verticalSpeed=0f;grounded=true}
        }
        terrain.update(player);syncPlayer()
    }

    private fun interact() {
        val p=Vector2(player.x,player.z)
        val nearbyCharacter = characterFiles.firstOrNull { (name, _, position) ->
            name in animeCharacters && p.dst2(position.x, position.z) < 10f
        }
        if (nearbyCharacter != null) {
            val (name, _, _) = nearbyCharacter
            val lines = when (name) {
                "Rudeus Greyrat" -> listOf(
                    "Rudeus: This valley has a strange flow of mana. I want to understand its source.",
                    "Rudeus: The shrine may be connected to the ancient teleportation ruins.",
                    "Rudeus: If we restore the crystals, perhaps the valley will reveal its secret."
                )
                "Roxy Migurdia" -> listOf(
                    "Roxy: A good mage observes before casting. The land itself can teach you.",
                    "Roxy: Your mana recovers slowly. Use spells with purpose, not panic.",
                    "Roxy: The runestones carry traces of an old water-based enchantment."
                )
                "Sylphiette" -> listOf(
                    "Sylphiette: The village feels peaceful, but the forest is full of surprises.",
                    "Sylphiette: I found unusual flowers near the eastern ridge. They glow after sunset.",
                    "Sylphiette: Please take care while exploring. The valley is larger than it looks."
                )
                else -> listOf(
                    "Eris: You look like you could use some training. Keep moving and stay alert!",
                    "Eris: There are old stones beyond the village. I wonder who built them.",
                    "Eris: Come back when you have explored more. I want to hear about your discoveries."
                )
            }
            val step = dialogueSteps[name] ?: 0
            dialogueSpeaker = name
            dialogueText = lines[step % lines.size]
            dialogueSteps[name] = step + 1
            dialogueVisible = true
            notify("$name is talking.")
            noticeTime = 12f
            return
        }
        if(p.dst2(5f,1f)<10f){
            if(quest==0){quest=1;notify("Guide: Find six Aether Crystals and bring them to the shrine.")}
            else if(collected.size>=6){quest=2;xp+=100;level=2;notify("Quest complete! The shrine is restored. +100 XP")}
            else notify("Guide: "+(6-collected.size)+" crystals remain. Follow the blue glow.")
            saveGame();return
        }
        if(p.dst2(-5f,0f)<9f){
            if(herbQuest==0){herbQuest=1;notify("Herbalist: Could you find three Moonflowers around the valley?")}
            else if(collectedFlowers.size>=3&&herbQuest==1){herbQuest=2;xp+=60;potionCount++;notify("Herbalist: Wonderful! +60 XP and a potion.")}
            else notify("Herbalist: Moonflowers found "+collectedFlowers.size+"/3.")
            saveGame();return
        }
        if(p.dst2(11f,4f)<9f){
            if(runeQuest==0){runeQuest=1;notify("Archivist: Find three ancient runestones beyond the village.")}
            else if(collectedRunes.size>=3&&runeQuest==1){runeQuest=2;xp+=80;mana=100f;notify("Archivist: The runes are restored. +80 XP, mana restored.")}
            else notify("Archivist: Runestones found "+collectedRunes.size+"/3.")
            saveGame();return
        }
        val chestIndex=chests.indices.firstOrNull{it !in openedChests && p.dst2(chests[it])<8f}
        if(chestIndex!=null){
            openedChests.add(chestIndex);potionCount++;xp+=20
            notify("Hidden chest opened! +1 potion, +20 XP.")
            rebuildCrystals();saveGame();return
        }
        val flowerIndex=moonflowers.indices.firstOrNull{it !in collectedFlowers && p.dst2(moonflowers[it])<8f}
        if(flowerIndex!=null){
            collectedFlowers.add(flowerIndex);xp+=8
            notify("Moonflower gathered: "+collectedFlowers.size+"/3")
            rebuildCrystals();saveGame();return
        }
        val runeIndex=runestones.indices.firstOrNull{it !in collectedRunes && p.dst2(runestones[it])<8f}
        if(runeIndex!=null){
            collectedRunes.add(runeIndex);mana=(mana+18f).coerceAtMost(100f);xp+=12
            notify("Ancient runestone discovered: "+collectedRunes.size+"/3")
            rebuildCrystals();saveGame();return
        }
        if(p.dst2(0f,-11f)<12f){
            if(quest==1&&collected.size>=6){quest=2;xp+=100;level=2;notify("The shrine awakens. Warm light fills the valley!")}
            else notify("The shrine is quiet. Speak to the village guide.")
            saveGame();return
        }
        val nearest=crystals.indices.filter{it !in collected}.minByOrNull{p.dst2(crystals[it])}
        if(nearest!=null&&p.dst2(crystals[nearest])<8f){
            collected.add(nearest);mana=(mana+12f).coerceAtMost(100f);xp+=15
            notify("Aether Crystal collected: "+collected.size+"/6  •  +15 XP")
            rebuildCrystals();saveGame()
        }else notify("Nothing nearby. Explore the valley.")
    }

    private fun castWard() {
        if(spellCooldown>0f||mana<20f){notify(if(mana<20f)"Not enough mana." else "Aether is recharging.");return}
        mana-=20f;spellCooldown=2.4f;wardTime=1.5f;notify("Aether Ward activated • protective barrier")
    }
    private fun castPulse() {
        if(spellCooldown>0f||mana<30f){notify(if(mana<30f)"Not enough mana." else "Aether is recharging.");return}
        mana-=30f;spellCooldown=2.8f;pulseTime=.9f
        val p=Vector2(player.x,player.z);var count=0
        crystals.indices.filter{it !in collected}.forEach{i->
            if(p.dst2(crystals[i])<36f){collected.add(i);count++}
        }
        if(count>0){xp+=count*15;mana=(mana+count*4f).coerceAtMost(100f);rebuildCrystals();saveGame()}
        notify(if(count>0)"Aether Pulse resonated with "+count+" crystal(s)." else "Aether Pulse released. The air shimmers.")
    }
    private fun usePotion() {
        if(potionCount<=0){notify("No restoration potions left.");return}
        if(health>=100f){notify("Health is already full.");return}
        potionCount--;health=(health+35f).coerceAtMost(100f);notify("Restoration potion used.")
    }
    private fun notify(text:String){notice=text;noticeTime=3.5f}
    private fun saveGame(){
        LocalSave.store(SaveData(
            playerX=player.x,playerZ=player.z,mana=mana,
            collectedSeeds=collected.size,questStage=quest,
            health=health,potions=potionCount,experience=xp,level=level,dayClock=dayClock,
            herbsCollected=collectedFlowers.size,runesCollected=collectedRunes.size,
            herbQuestStage=herbQuest,runeQuestStage=runeQuest,
            openedChests=openedChests.fold(0){mask,i->mask or (1 shl i)}
        ))
    }
    
    override fun render(delta:Float) {
        val dt=delta.coerceIn(0f,.05f)
        move(dt)
        val area = when {
            abs(player.x) > 20f || abs(player.z) > 18f -> "ruins"
            player.x in -12f..12f && player.z in -13f..14f -> "village"
            dayClock % 90f > 62f -> "night"
            else -> "forest"
        }
        audio.setArea(area)
        mana=(mana+dt*2.2f).coerceAtMost(100f)
        spellCooldown=(spellCooldown-dt).coerceAtLeast(0f)
        wardTime=(wardTime-dt).coerceAtLeast(0f)
        pulseTime=(pulseTime-dt).coerceAtLeast(0f)
        dayClock+=dt;autosave+=dt;noticeTime-=dt
        if (noticeTime <= 0f) dialogueVisible = false
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        if(autosave>18f){autosave=0f;saveGame()}
        val daylight=.5f+.5f*sin(dayClock/45f)
        val sky=Color(.035f+.25f*daylight,.06f+.34f*daylight,.12f+.42f*daylight,1f)
        Gdx.gl.glClearColor(sky.r,sky.g,sky.b,1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        sun.set(.35f+.65f*daylight,.38f+.55f*daylight,.52f+.42f*daylight,-.5f,-.8f,-.25f)
        updateCamera(Gdx.graphics.width,Gdx.graphics.height)
        models.begin(camera)
        terrain.render(models,env)
        animeCharacters.values.forEach { character ->
            character.scene.animationController?.update(dt)
            models.render(character.scene, env)
        }
        environmentAssets.values.forEach { loaded ->
            loaded.instances.forEach { instance ->
                if (instance.modelInstance.transform.getTranslation(Vector3()).dst2(player) < 72f * 72f) {
                    models.render(instance, env)
                }
            }
        }
        props.forEach{models.render(it,env)}
        playerParts.forEach{models.render(it,env)}
        models.end()
        drawHud()
    }

    private fun drawHud() {
        val daylight=.5f+.5f*sin(dayClock/45f)
        val w=Gdx.graphics.width.toFloat();val h=Gdx.graphics.height.toFloat()
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapes.projectionMatrix.setToOrtho2D(0f,0f,w,h)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(.025f,.045f,.075f,.82f);shapes.rect(12f,h-76f,260f,62f)
        shapes.color=Color(.18f,.72f,.48f,1f);shapes.rect(24f,h-42f,150f*health/100f,7f)
        shapes.color=Color(.12f,.58f,.9f,1f);shapes.rect(24f,h-59f,150f*mana/100f,7f)
        val joyX = if (movePointer >= 0) stickCenter.x else w * .14f
        val joyY = if (movePointer >= 0) stickCenter.y else h * .18f
        shapes.color=Color(.025f,.045f,.075f,.62f);shapes.circle(joyX,joyY,stickRadius+12f)
        shapes.color=Color(.38f,.66f,.76f,.88f);shapes.circle(joyX+stick.x*stickRadius,joyY+stick.y*stickRadius,stickRadius*.36f)
        action(w*.87f,h*.18f);action(w*.87f,h*.39f);action(w*.87f,h*.60f)
        action(w*.87f,h*.81f);action(w*.72f,h*.81f);action(w*.57f,h*.81f)
        if(wardTime>0f){shapes.color=Color(.2f,.75f,1f,.3f);shapes.circle(w*.5f,h*.5f,60f+(1.5f-wardTime)*50f)}
        if(pulseTime>0f){shapes.color=Color(.25f,.85f,1f,.35f);shapes.circle(w*.5f,h*.5f,(1f-pulseTime)*180f+20f)}
        if(inventoryVisible){
            shapes.color=Color(.025f,.045f,.075f,.94f);shapes.rect(w*.32f,h*.30f,w*.38f,h*.42f)
            shapes.color=Color(.28f,.62f,.76f,.9f);shapes.rect(w*.32f,h*.70f,w*.38f,4f)
        }
        if(mapVisible){
            shapes.color=Color(.025f,.045f,.075f,.92f);shapes.rect(w*.76f,h*.57f,w*.21f,h*.34f)
            shapes.color=Color(.2f,.35f,.28f,1f);shapes.rect(w*.775f,h*.59f,w*.18f,h*.30f)
            shapes.color=Color(.9f,.85f,.55f,1f);shapes.circle(w*.865f,h*.74f,5f)
            shapes.color=Color(.25f,.88f,1f,1f)
            crystals.indices.filter{it !in collected}.forEach{i->
                val px=w*.865f+(crystals[i].x-player.x)*3f
                val py=h*.74f+(crystals[i].y-player.z)*3f
                if(px>w*.78f&&px<w*.95f&&py>h*.60f&&py<h*.88f)shapes.circle(px,py,3f)
            }
        }
        if (dialogueVisible) {
            shapes.color = Color(.018f,.035f,.065f,.94f)
            shapes.rect(w*.22f,h*.055f,w*.56f,h*.16f)
            shapes.color = Color(.28f,.72f,.9f,1f)
            shapes.rect(w*.22f,h*.205f,w*.56f,3f)
        }
        shapes.end()
        hud.projectionMatrix.setToOrtho2D(0f,0f,w,h);hud.begin()
        font.color=Color.WHITE;font.data.setScale(1f)
        font.draw(hud,"LV "+level+"   AETHER VALLEY   •   "+if(daylight>.5f)"DAY" else "NIGHT",24f,h-20f)
        font.data.setScale(.78f);font.draw(hud,"HP",24f,h-32f);font.draw(hud,"MP",24f,h-49f)
        font.draw(hud,"CRYSTALS "+collected.size+"/6",24f,h-68f)
        font.draw(hud,"JUMP",w*.84f,h*.18f+5f);font.draw(hud,"RUN",w*.85f,h*.39f+5f)
        font.draw(hud,"TALK",w*.84f,h*.60f+5f);font.draw(hud,"WARD",w*.84f,h*.81f+5f)
        font.draw(hud,"PULSE",w*.69f,h*.81f+5f);font.draw(hud,"POTION",w*.54f,h*.81f+5f)
        font.draw(hud,"QUEST",w*.93f,h*.94f);font.draw(hud,"BAG",w*.82f,h*.94f);font.draw(hud,"MAP",w*.70f,h*.94f)
        if(questVisible){
            font.color=Color(.95f,.88f,.68f,1f)
            font.draw(hud,"QUEST • "+if(quest==2)"SHRINE RESTORED" else if(quest==1)"Find six Aether Crystals" else "Speak to the village guide",24f,h-96f)
            font.color=Color.WHITE
            font.draw(hud,if(quest==2)"The valley is at peace." else "Guide: beside the village houses",24f,h-116f)
            font.color=Color(.72f,.88f,.78f,1f);font.data.setScale(.68f)
            font.draw(hud,"SIDE • Moonflowers "+collectedFlowers.size+"/3  |  Runes "+collectedRunes.size+"/3",24f,h-136f)
        }
        if(inventoryVisible){
            font.color=Color(.95f,.91f,.78f,1f);font.data.setScale(1.05f)
            font.draw(hud,"ADVENTURER'S SATCHEL",w*.35f,h*.67f)
            font.data.setScale(.9f);font.color=Color.WHITE
            font.draw(hud,"Aether Crystals: "+collected.size+"/6",w*.35f,h*.61f)
            font.draw(hud,"Restoration Potions: "+potionCount,w*.35f,h*.56f)
            font.draw(hud,"Experience: "+xp+"   •   Level: "+level,w*.35f,h*.51f)
            font.draw(hud,"Mana: "+mana.toInt()+"/100",w*.35f,h*.46f)
            font.draw(hud,"Moonflowers: "+collectedFlowers.size+"/3",w*.35f,h*.42f)
            font.draw(hud,"Runestones: "+collectedRunes.size+"/3",w*.35f,h*.38f)
            font.color=Color(.65f,.78f,.85f,1f);font.data.setScale(.72f)
            font.draw(hud,"Tap the satchel icon to close",w*.35f,h*.36f)
        }
        if(mapVisible){
            font.color=Color.WHITE;font.data.setScale(.72f)
            font.draw(hud,"VALLEY MAP",w*.79f,h*.89f)
            font.draw(hud,"You are the gold marker",w*.78f,h*.585f)
        }
        if (dialogueVisible) {
            font.color = Color(.55f,.84f,1f,1f); font.data.setScale(.82f)
            font.draw(hud,dialogueSpeaker,w*.245f,h*.175f)
            font.color = Color.WHITE; font.data.setScale(.78f)
            font.draw(hud,dialogueText,w*.245f,h*.125f,w*.51f, com.badlogic.gdx.utils.Align.left,true)
            font.color = Color(.7f,.78f,.86f,1f); font.data.setScale(.62f)
            font.draw(hud,"TALK / E — continue",w*.72f,h*.075f)
        }
        if(noticeTime>0f){font.color=Color(.98f,.92f,.72f,1f);font.data.setScale(.95f);font.draw(hud,notice,w*.28f,h*.16f)}
        font.color=Color(.78f,.83f,.9f,1f);font.data.setScale(.72f)
        font.draw(hud,"E: interact  Q: ward  F: pulse  I: inventory  J: quest  •  BACK: menu",18f,18f)
        hud.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }
    private fun action(x:Float,y:Float){shapes.color=Color(.12f,.25f,.34f,.86f);shapes.circle(x,y,46f)}
    override fun resize(width:Int,height:Int)=updateCamera(width,height)
    override fun pause(){saveGame()}
    override fun resume(){Gdx.input.inputProcessor=input}
    override fun hide(){dispose()}
    override fun dispose(){
        if(disposed)return
        disposed=true;saveGame();audio.dispose();models.dispose();hud.dispose();shapes.dispose();font.dispose()
        playerModels.forEach{it.dispose()};propsModels.forEach{it.dispose()};terrain.dispose()
        animeCharacters.values.forEach { it.asset.dispose() }; animeCharacters.clear()
        environmentAssets.values.forEach { it.asset.dispose() }; environmentAssets.clear()
    }
}

private class Terrain(private val builder:ModelBuilder,private val usage:Long){
    private data class Chunk(val objects:MutableList<ModelInstance>,val blockers:MutableList<Pair<Vector2,Float>>)
    private val chunks=mutableMapOf<Long,Chunk>()
    private val models=mutableListOf<Model>()
    private val textures=mutableListOf<Texture>()
    private val size=28f

    fun loadTextures() {
        if (models.isNotEmpty()) return
        val names = listOf("grass", "bark", "leaves", "stone", "dirt", "sand", "crystal", "roof")
        names.forEach { name ->
            val texture = Texture(Gdx.files.internal("textures/$name.png"), true)
            texture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat)
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
            textures.add(texture)
        }
        fun material(index: Int, repeat: Float = 1f): Material {
            val diffuse = TextureAttribute.createDiffuse(textures[index])
            diffuse.scaleU = repeat
            diffuse.scaleV = repeat
            return Material(diffuse)
        }
        // Terrain chunks are 28 metres wide; repeat the albedo instead of stretching
        // one tiny tile over the whole chunk.
        models.add(builder.createBox(1f,.35f,1f,material(0, 7f),usage))
        models.add(builder.createBox(.42f,1.8f,.42f,material(1, 2f),usage))
        models.add(builder.createSphere(2.2f,2.2f,2.2f,16,16,material(2, 2f),usage))
        models.add(builder.createBox(.9f,.7f,.8f,material(3, 2f),usage))
        models.add(builder.createBox(2.5f,.16f,2.5f,material(4, 5f),usage))
        models.add(builder.createSphere(1.25f,1.25f,1.25f,14,14,material(2, 2f),usage))
        models.add(builder.createBox(.55f,.18f,.55f,material(5, 2f),usage))
        models.add(builder.createSphere(.42f,.42f,.42f,12,12,material(6, 1f),usage))
        // Low-poly conifer/oak silhouettes: a tapered trunk and layered crowns.
        models.add(builder.createCylinder(.62f, 2.35f, .62f, 10, Material(TextureAttribute.createDiffuse(textures[1])), usage))
        models.add(builder.createCone(3.7f, 3.2f, 3.7f, 9, Material(TextureAttribute.createDiffuse(textures[2])), usage))
        models.add(builder.createCone(2.8f, 2.8f, 2.8f, 9, Material(TextureAttribute.createDiffuse(textures[2])), usage))
    }
    fun update(p:Vector3){
        val cx=floor(p.x/size).toInt();val cz=floor(p.z/size).toInt();val keep=mutableSetOf<Long>()
        for(x in cx-2..cx+2)for(z in cz-2..cz+2){val k=key(x,z);keep.add(k);if(k !in chunks)chunks[k]=build(x,z)}
        chunks.keys.retainAll(keep)
    }
    private fun build(cx:Int,cz:Int):Chunk{
        val objects=mutableListOf<ModelInstance>();val blockers=mutableListOf<Pair<Vector2,Float>>()
        val ox=cx*size;val oz=cz*size
        objects.add(ModelInstance(models[0]).apply{transform.setToScaling(size,1f,size);transform.setTranslation(ox+size/2f,-.24f,oz+size/2f)})
        val r=Random((cx.toLong()*73856093L) xor (cz.toLong()*19349663L))
        repeat(18){
            val x=ox+2f+r.nextFloat()*(size-4f);val z=oz+2f+r.nextFloat()*(size-4f)
            if(kotlin.math.abs(x)<12f&&kotlin.math.abs(z)<14f)return@repeat
            val kind=r.nextFloat()
            if(kind<.62f){
                val scale = .82f + r.nextFloat() * .52f
                objects.add(ModelInstance(models[8]).apply {
                    transform.setToScaling(scale, scale, scale)
                    transform.setTranslation(x, 1.12f * scale, z)
                })
                objects.add(ModelInstance(models[9]).apply {
                    transform.setToScaling(scale, scale, scale)
                    transform.setTranslation(x, 2.45f * scale, z)
                })
                objects.add(ModelInstance(models[10]).apply {
                    transform.setToScaling(scale, scale, scale)
                    transform.setTranslation(x, 3.55f * scale, z)
                })
                blockers.add(Vector2(x,z) to 1.05f * scale)
            }else if(kind<.82f){
                objects.add(ModelInstance(models[3]).apply{transform.setToTranslation(x,.35f,z)})
                blockers.add(Vector2(x,z) to .7f)
            }else{
                val shrub=if(kind<.91f)models[5] else models[7]
                val scale=.45f+r.nextFloat()*.55f
                objects.add(ModelInstance(shrub).apply{transform.setToScaling(scale,scale,scale);transform.setTranslation(x,.45f*scale,z)})
                if(r.nextBoolean()) objects.add(ModelInstance(models[6]).apply{transform.setToTranslation(x+.45f,.18f,z+.3f)})
            }
        }
        if(cx==0)for(i in 0..5)objects.add(ModelInstance(models[4]).apply{transform.setToTranslation(0f,-.05f,-4f-i*3.4f)})
        return Chunk(objects,blockers)
    }
    fun blocked(x:Float,z:Float,radius:Float):Boolean{
        for(c in chunks.values)for((center,r)in c.blockers){val dx=x-center.x;val dz=z-center.y;val sum=radius+r;if(dx*dx+dz*dz<sum*sum)return true}
        return listOf(Vector2(8f,8f),Vector2(-8f,10f),Vector2(0f,-11f)).any{Vector2(x,z).dst2(it)<5.2f}
    }
    fun render(batch:ModelBatch,env:Environment){chunks.values.forEach{c->c.objects.forEach{batch.render(it,env)}}}
    fun dispose(){chunks.clear();models.forEach{it.dispose()};models.clear();textures.forEach{it.dispose()};textures.clear()}
    private fun key(x:Int,z:Int)=(x.toLong() shl 32) xor (z.toLong() and 0xffffffffL)
}
