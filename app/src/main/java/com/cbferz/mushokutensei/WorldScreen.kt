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
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader
import com.badlogic.gdx.graphics.g3d.utils.DefaultShaderProvider
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.collision.BoundingBox
import net.mgsx.gltf.loaders.glb.GLBLoader
import net.mgsx.gltf.loaders.gltf.GLTFLoader
import net.mgsx.gltf.scene3d.scene.Scene
import net.mgsx.gltf.scene3d.scene.SceneAsset
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.math.Quaternion
import com.badlogic.gdx.graphics.g3d.model.Node
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import com.cbferz.mushokutensei.physics.PhysicsWorld

/** Offline third-person fantasy RPG. Geometry is generated locally at startup. */
internal class WorldScreen(private val game: MushokuGame) : ScreenAdapter() {
    // The bundled Rudeus GLB has 136 joints; libGDX's default shader palette is only 12.
    // Configure a palette large enough for the complete skin, with a small safety margin.
    private val models = ModelBatch(
        DefaultShaderProvider(DefaultShader.Config().apply { numBones = 144 })
    )
    private val env = Environment()
    private val environmentCycle = EnvironmentCycle(env)
    private val camera = PerspectiveCamera(67f, 1f, 1f)
    private val builder = ModelBuilder()
    private val usage = VertexAttributes.Usage.Position.toLong() or
        VertexAttributes.Usage.Normal.toLong() or VertexAttributes.Usage.TextureCoordinates.toLong()
    private val physics = PhysicsWorld()
    private val physicsProps = PhysicsProps(physics, builder, usage)
    private val townDistrict = TownDistrict(builder, usage, physics)
    private val terrain = Terrain(builder, usage, physics)
    private val audio = AudioManager()
    private val combat = CombatSystem()
    private val npcSystem by lazy {
        NPCSystem(builder, { x, z, radius -> terrain.blocked(x, z, radius) || physics.isBlocked(x, z, radius) }) { damage ->
            health = (health - damage).coerceAtLeast(0f)
            if (health <= 0f) notify("You were defeated. Return to the village to recover.")
        }
    }
    private val hud = SpriteBatch()
    private val shapes = ShapeRenderer()
    private val font = BitmapFont()
    private val saved = LocalSave.load()
    private val player = Vector3(saved.playerX, 0f, saved.playerZ)
    private val playerModels = mutableListOf<Model>()
    private val playerParts = mutableListOf<ModelInstance>()
    private var playerCharacterAsset: SceneAsset? = null
    private var playerCharacterScene: Scene? = null
    private var playerCharacterScale = 1f
    private val playerCharacterFloorAnchor = Vector3()
    private var playerIdleAnimationId: String? = null
    private var playerWalkAnimationId: String? = null
    private var playerActiveAnimationId: String? = null
    private val playerRigNodes = mutableMapOf<String, Node>()
    private val playerRigBaseRotations = mutableMapOf<String, Quaternion>()
    private val propsModels = mutableListOf<Model>()
    private val props = mutableListOf<ModelInstance>()
    private data class LoadedNature(val asset: SceneAsset, val instances: MutableList<Scene>)
    private data class NatureModelSpec(val path: String, val targetHeight: Float, val positions: List<Vector3>)
    private val natureAssets = mutableListOf<LoadedNature>()
    private val crystals = listOf(Vector2(3f,-5f), Vector2(13f,2f), Vector2(-9f,8f), Vector2(-15f,-8f), Vector2(19f,-12f), Vector2(1f,17f))
    private val moonflowers = listOf(Vector2(-17f,5f), Vector2(18f,13f), Vector2(-22f,-18f))
    private val runestones = listOf(Vector2(23f,-5f), Vector2(-25f,15f), Vector2(7f,24f))
    private val chests = listOf(Vector2(-17f,-15f), Vector2(20f,20f), Vector2(-26f,-2f))
    private val collectedFlowers = mutableSetOf<Int>().apply { addAll(0 until saved.herbsCollected.coerceIn(0,3)) }
    private val collectedRunes = mutableSetOf<Int>().apply { addAll(0 until saved.runesCollected.coerceIn(0,3)) }
    private val openedChests = mutableSetOf<Int>().apply { for(i in 0..2) if((saved.openedChests and (1 shl i)) != 0) add(i) }
    private var staticPropCount = 0
    private val collected = mutableSetOf<Int>().apply { addAll(0 until saved.collectedSeeds.coerceIn(0,6)) }
    private var firstStepsCompleted = collected.size >= 3
    private var mana = saved.mana.coerceIn(0f,100f)
    private var health = saved.health
    private var potionCount = saved.potions
    private var xp = saved.experience
    private var lastCombatDefeated = 0
    private var level = saved.level
    private var yaw = 0f
    private var pitch = 18f
    private var cameraDistance = 10f
    private val stick = Vector2()
    private val stickCenter = Vector2()
    private var stickRadius = 72f
    private val moveVelocity = Vector2()
    private var facingYaw = 0f
    private var movePointer = -1
    private var lookPointer = -1
    private var runPointer = -1
    private var lastX = 0f
    private var lastY = 0f
    private var running = false
    private var jumpRequested = false
    private var grounded = true
    private var verticalSpeed = 0f
    private var jumpBuffer = 0f
    private var coyoteTime = 0f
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
    private var inventoryVisible = false
    private var shopVisible = false
    private var gold = saved.gold.coerceIn(0, 999999)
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

            if (shopVisible) {
                when {
                    x > w * .68f && y > h * .65f -> shopVisible = false
                    x > w * .31f && x < w * .69f && y > h * .39f && y < h * .49f -> buyShopPotion()
                    x > w * .31f && x < w * .69f && y > h * .27f && y < h * .37f -> buyShopEther()
                }
                return true
            }

            // Left lower quadrant is reserved for movement. Right upper area is camera-look.
            if (x < w * .46f && y < h * .62f && movePointer == -1) {
                movePointer = pointer
                stickCenter.set(w * .145f, h * .19f)
                updateStick(x, y)
                return true
            }

            // Compact action cluster, with hit targets scaled to the device's short edge.
            if (y < h * .43f && x > w * .56f) {
                when {
                    controlHit(x, y, .91f, .17f) -> jumpRequested = true
                    controlHit(x, y, .77f, .17f) -> { running = true; runPointer = pointer }
                    controlHit(x, y, .63f, .17f) -> interact()
                    controlHit(x, y, .91f, .37f) -> castWard()
                    controlHit(x, y, .77f, .37f) -> castBolt()
                    controlHit(x, y, .63f, .37f) -> usePotion()
                    else -> { lookPointer = pointer; lastX = x; lastY = y }
                }
                return true
            }

            // Small utility strip is kept at the top edge, away from movement and camera gestures.
            if (y > h * .82f && x > w * .58f) {
                when {
                    controlHit(x, y, .82f, .91f) -> inventoryVisible = !inventoryVisible
                    controlHit(x, y, .70f, .91f) -> mapVisible = !mapVisible
                    else -> { lookPointer = pointer; lastX = x; lastY = y }
                }
                return true
            }

            if (x > w * .46f) {
                lookPointer = pointer
                lastX = x
                lastY = y
            }
            return true
        }

        override fun touchDragged(sx: Int, sy: Int, pointer: Int): Boolean {
            val x = sx.toFloat()
            val y = Gdx.graphics.height - sy.toFloat()
            if (pointer == movePointer) updateStick(x, y)
            if (pointer == lookPointer) {
                val scale = (720f / Gdx.graphics.height.coerceAtLeast(1)).coerceIn(.65f, 1.35f)
                yaw = (yaw - (x - lastX) * .19f * scale) % 360f
                pitch = (pitch + (y - lastY) * .13f * scale).coerceIn(12f, 42f)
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
                Input.Keys.ESCAPE, Input.Keys.BACK -> { if (shopVisible) shopVisible = false else { saveGame(); game.returnToMenu() }; return true }
                Input.Keys.SPACE -> jumpRequested = true
                Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT -> running = true
                Input.Keys.E -> interact()
                Input.Keys.Q -> castWard()
                Input.Keys.F -> castPulse()
                Input.Keys.I -> inventoryVisible = !inventoryVisible
            }
            return false
        }

        override fun keyUp(key: Int): Boolean {
            if (key == Input.Keys.SHIFT_LEFT || key == Input.Keys.SHIFT_RIGHT) running = false
            return false
        }

        override fun scrolled(x: Float, y: Float): Boolean {
            cameraDistance = (cameraDistance + y * .55f).coerceIn(6.2f, 12f)
            return true
        }
    }

    override fun show() {
        CrashLog.stage("WorldScreen.show: begin")
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        CrashLog.stage("WorldScreen: loading textures")
        terrain.loadTextures()
        CrashLog.stage("WorldScreen: textures loaded")
        audio.startAmbient()
        CrashLog.stage("WorldScreen: audio started")
        buildPlayer()
        CrashLog.stage("WorldScreen: player built")
        buildVillage()
        townDistrict.build()
        CrashLog.stage("WorldScreen: village district built")
        npcSystem.totalCount // Force NPC creation on the GL thread after GDX initialization.
        CrashLog.stage("WorldScreen: NPC roster initialized")
        loadNatureAssets()
        CrashLog.stage("WorldScreen: nature assets done")
        terrain.update(player)
        CrashLog.stage("WorldScreen: terrain chunks built")
        physics.player.teleport(player.x, 0f, player.z)
        physicsProps.populate()
        CrashLog.stage("WorldScreen: physics ready (static colliders=${physics.staticCount}, props=${physicsProps.count})")
        Gdx.input.inputProcessor=input
        resize(Gdx.graphics.width,Gdx.graphics.height)
        CrashLog.stage("WorldScreen.show: end")
    }

    /** Loads a small runtime selection from the bundled CC0 world library. */
    private fun loadNatureAssets() {
        val specs = listOf(
            NatureModelSpec(
                "world/nature/ultimate-stylized/glTF_Mobile/BirchTree_1.gltf", 5.2f,
                listOf(Vector3(-22f,0f,-10f), Vector3(-27f,0f,4f), Vector3(-18f,0f,19f),
                    Vector3(21f,0f,-18f), Vector3(27f,0f,7f))
            ),
            NatureModelSpec(
                "world/nature/ultimate-stylized/glTF_Mobile/Bush.gltf", 1.35f,
                listOf(Vector3(-14f,0f,-16f), Vector3(-12f,0f,18f), Vector3(14f,0f,-16f),
                    Vector3(17f,0f,15f), Vector3(24f,0f,1f), Vector3(-25f,0f,12f))
            ),
            NatureModelSpec(
                "world/nature/mega-kit/glTF_Mobile/CommonTree_1.gltf", 5.4f,
                listOf(Vector3(-34f,0f,-17f), Vector3(34f,0f,-26f), Vector3(8f,0f,34f))
            ),
            NatureModelSpec(
                "world/kenney/nature/cliff_large_rock.glb", 4.2f,
                listOf(Vector3(-36f,0f,-4f), Vector3(36f,0f,4f), Vector3(0f,0f,38f))
            ),
            NatureModelSpec(
                "world/kenney/nature/campfire_stones.glb", .8f,
                listOf(Vector3(-18f,0f,20f), Vector3(26f,0f,-24f))
            ),
            NatureModelSpec(
                "world/kenney/nature/flower_purpleA.glb", .65f,
                listOf(Vector3(-15f,0f,-8f), Vector3(-13f,0f,13f), Vector3(14f,0f,-11f))
            ),
            NatureModelSpec(
                "world/kenney/nature/flower_redA.glb", .65f,
                listOf(Vector3(19f,0f,12f), Vector3(-24f,0f,17f), Vector3(26f,0f,-13f))
            ),
            NatureModelSpec(
                "world/kenney/nature/crop_pumpkin.glb", .9f,
                listOf(Vector3(8f,0f,12f), Vector3(9.5f,0f,12f), Vector3(11f,0f,12f))
            ),
            NatureModelSpec(
                "world/kenney/nature/fence_simple.glb", 1.4f,
                listOf(Vector3(10f,0f,15f), Vector3(11.5f,0f,15f), Vector3(13f,0f,15f))
            )
        )

        specs.forEach { spec ->
            val file = Gdx.files.internal(spec.path)
            if (!file.exists()) return@forEach
            var loadedAsset: SceneAsset? = null
            try {
                val asset = if (spec.path.endsWith(".glb", ignoreCase = true)) {
                    GLBLoader().load(file)
                } else {
                    GLTFLoader().load(file)
                }
                loadedAsset = asset
                val firstScene = Scene(asset.scene)
                val bounds = BoundingBox()
                firstScene.modelInstance.calculateBoundingBox(bounds)
                val sourceHeight = bounds.getHeight()
                val scale = if (sourceHeight > 0.001f) spec.targetHeight / sourceHeight else 1f
                val instances = mutableListOf<Scene>()
                spec.positions.forEachIndexed { index, position ->
                    val scene = if (index == 0) firstScene else Scene(asset.scene)
                    scene.modelInstance.transform.setToScaling(scale, scale, scale)
                    scene.modelInstance.transform.rotate(Vector3.Y, (index * 47f) % 360f)
                    scene.modelInstance.transform.setTranslation(position)
                    instances.add(scene)
                }
                natureAssets.add(LoadedNature(asset, instances))
            } catch (error: Exception) {
                loadedAsset?.dispose()
                Gdx.app.error("AetherValley", "Could not load nature model " + spec.path, error)
            }
        }
        Gdx.app.log("AetherValley", "Loaded " + natureAssets.size + " nature model groups")
    }

    private fun makeBox(w:Float,h:Float,d:Float,c:Color):Model =
        builder.createBox(w,h,d,Material(ColorAttribute.createDiffuse(c)),usage)
    private fun makeSphere(s:Float,c:Color):Model =
        builder.createSphere(s,s,s,14,14,Material(ColorAttribute.createDiffuse(c)),usage)

    private fun buildPlayer() {
        // Prefer the bundled rigged character model. The ModelBatch shader palette
        // is configured for 144 joints, enough for this 136-joint skin.
        // Keep the procedural model as a defensive fallback for unsupported devices.
        playerCharacterScene = null
        playerCharacterAsset?.dispose()
        playerCharacterAsset = null

        val characterFile = Gdx.files.internal("characters/rudeus.glb")
        if (characterFile.exists()) {
            try {
                val asset = GLBLoader().load(characterFile)
                val scene = Scene(asset.scene)
                val bounds = BoundingBox()
                scene.modelInstance.calculateBoundingBox(bounds)
                val sourceHeight = bounds.getHeight()
                check(sourceHeight > 0.001f) { "Rudeus GLB has empty model bounds" }

                // Normalize the imported avatar to a human scale and anchor its actual
                // bounding-box floor at the physics body's feet. Some GLBs have an
                // off-centre armature origin; translating the root directly to player
                // makes the mesh float or intersect the camera.
                playerCharacterScale = (1.88f / sourceHeight).coerceIn(0.001f, 4f)
                val center = bounds.getCenter(Vector3())
                playerCharacterFloorAnchor.set(center.x, bounds.min.y, center.z)
                    .scl(playerCharacterScale)
                    .rotate(Vector3.Y, 180f)
                val floorAnchor = playerCharacterFloorAnchor
                scene.modelInstance.transform.setToScaling(
                    playerCharacterScale, playerCharacterScale, playerCharacterScale
                )
                scene.modelInstance.transform.rotate(Vector3.Y, 180f)
                scene.modelInstance.transform.setTranslation(
                    player.x - floorAnchor.x,
                    player.y - floorAnchor.y,
                    player.z - floorAnchor.z
                )

                // Use the asset's real skeletal clips when present. Never leave a
                // skinned avatar in an arbitrary bind/T-pose if an idle clip exists.
                val clips = scene.modelInstance.animations
                playerIdleAnimationId = null
                playerWalkAnimationId = null
                playerActiveAnimationId = null
                for (i in 0 until clips.size) {
                    val id = clips[i].id
                    val key = id.lowercase()
                    if (playerIdleAnimationId == null &&
                        (key.contains("idle") || key.contains("stand"))) playerIdleAnimationId = id
                    if (playerWalkAnimationId == null &&
                        (key.contains("walk") || key.contains("run"))) playerWalkAnimationId = id
                }
                if (clips.size > 0) {
                    if (playerIdleAnimationId == null) playerIdleAnimationId = clips[0].id
                    playerActiveAnimationId = playerIdleAnimationId
                    scene.animationController?.setAnimation(playerActiveAnimationId, -1)
                }

                // This particular Rudeus GLB contains a 136-joint skin but NO
                // animation clips. Cache the actual arm/leg joints and their bind
                // rotations so the game can pose the rig procedurally instead of
                // displaying the imported bind pose with both arms stretched out.
                playerRigNodes.clear()
                playerRigBaseRotations.clear()
                val rigJointIds = listOf(
                    "arm_L0_0_jnt_092", "arm_R0_0_jnt_0115",
                    "arm_L0_1_jnt_093", "arm_R0_1_jnt_0116",
                    "leg_L0_0_jnt_08", "leg_R0_0_jnt_013",
                    "leg_L0_1_jnt_09", "leg_R0_1_jnt_014"
                )
                rigJointIds.forEach { id ->
                    val joint = scene.modelInstance.getNode(id, true)
                    if (joint != null) {
                        playerRigNodes[id] = joint
                        playerRigBaseRotations[id] = joint.rotation.cpy()
                    }
                }
                Gdx.app.log("AetherValley",
                    "Rig joints cached=" + playerRigNodes.size + "/" + rigJointIds.size +
                        "; animation clips=" + clips.size)
                playerCharacterAsset = asset
                playerCharacterScene = scene
                Gdx.app.log("AetherValley",
                    "Loaded Rudeus GLB: height=$sourceHeight, clips=" +
                        (0 until clips.size).joinToString { clips[it].id } +
                        ", shader bone palette=144")
            } catch (error: Exception) {
                playerCharacterAsset?.dispose()
                playerCharacterAsset = null
                playerCharacterScene = null
                Gdx.app.error("AetherValley", "Rudeus GLB failed; using safe fallback model", error)
            }
        } else {
            Gdx.app.error("AetherValley", "characters/rudeus.glb is missing; using safe fallback model")
        }

        if (playerCharacterScene == null) {
            Gdx.app.log("AetherValley", "Using detailed procedural anime adventurer fallback")
            fun sphere(color: Color) {
                val model = makeSphere(1f, color)
                playerModels.add(model)
                playerParts.add(ModelInstance(model))
            }
            fun box(color: Color) {
                val model = makeBox(1f, 1f, 1f, color)
                playerModels.add(model)
                playerParts.add(ModelInstance(model))
            }
            val robe = Color(.12f, .22f, .43f, 1f)
            val robeLight = Color(.20f, .34f, .58f, 1f)
            val skin = Color(.91f, .72f, .59f, 1f)
            val hair = Color(.48f, .29f, .16f, 1f)
            val hairLight = Color(.62f, .39f, .22f, 1f)
            val leather = Color(.30f, .19f, .12f, 1f)
            val ivory = Color(.88f, .84f, .72f, 1f)
            val eye = Color(.10f, .34f, .62f, 1f)

            sphere(robe); sphere(ivory); sphere(skin); sphere(hair); sphere(hair)
            sphere(hairLight); sphere(hairLight); sphere(hairLight); sphere(eye); sphere(eye)
            sphere(skin); box(robeLight); sphere(robeLight); sphere(robeLight); sphere(skin)
            sphere(skin); sphere(robe); sphere(robe); box(leather); box(leather); box(leather)
            box(Color(.76f, .58f, .24f, 1f)); box(leather); sphere(hairLight); sphere(hairLight)
            sphere(skin); sphere(skin); sphere(skin); sphere(hair); sphere(hair)
            sphere(hairLight); sphere(hairLight); sphere(hair); sphere(hair)
            box(ivory); box(robeLight); box(robeLight); box(ivory); box(ivory)
            sphere(ivory); sphere(ivory); box(leather); box(leather); sphere(robeLight)
            sphere(robeLight); box(leather); box(leather); sphere(Color(.76f, .58f, .24f, 1f))
            sphere(hairLight); sphere(hairLight); sphere(ivory); sphere(ivory)
            sphere(Color(.55f, .25f, .25f, 1f)); box(robe)
        }

        facingYaw = 180f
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

    /** Procedural walk/idle pose for the bundled rig, whose GLB has no clips. */
    private fun updateProceduralPlayerRig() {
        val moving = moveVelocity.len2() > .02f
        val swing = if (moving) sin(walkClock) * 12f else 0f
        fun rotateJoint(id: String, axis: Vector3, degrees: Float) {
            val node = playerRigNodes[id] ?: return
            val base = playerRigBaseRotations[id] ?: return
            node.rotation.set(base).mul(Quaternion().setFromAxis(axis, degrees))
        }

        // Relaxed neutral pose: rotate the shoulder joints in their local
        // roll plane, not the previous yaw plane that pushed the forearms
        // forward into a stiff "zombie" reach. Keep the arms close to the robe.
        rotateJoint("arm_L0_0_jnt_092", Vector3.Z, 76f + swing * .10f)
        rotateJoint("arm_R0_0_jnt_0115", Vector3.Z, -76f - swing * .10f)
        rotateJoint("arm_L0_1_jnt_093", Vector3.Z, -14f)
        rotateJoint("arm_R0_1_jnt_0116", Vector3.Z, 14f)

        // Leg swing is around the forward/back axis; small knee flex prevents
        // the stiff dangling-leg look without exaggerated marching.
        rotateJoint("leg_L0_0_jnt_08", Vector3.X, if (moving) -swing else 0f)
        rotateJoint("leg_R0_0_jnt_013", Vector3.X, if (moving) swing else 0f)
        rotateJoint("leg_L0_1_jnt_09", Vector3.X, if (moving) maxOf(0f, swing) * .35f else 0f)
        rotateJoint("leg_R0_1_jnt_014", Vector3.X, if (moving) maxOf(0f, -swing) * .35f else 0f)
        playerCharacterScene?.modelInstance?.calculateTransforms()
    }

    private fun syncPlayer() {
        playerCharacterScene?.let { scene ->
            val floorAnchor = playerCharacterFloorAnchor.cpy()
                .rotate(Vector3.Y, facingYaw - 180f)
            scene.modelInstance.transform.setToScaling(
                playerCharacterScale, playerCharacterScale, playerCharacterScale
            )
            scene.modelInstance.transform.rotate(Vector3.Y, facingYaw)
            scene.modelInstance.transform.setTranslation(
                player.x - floorAnchor.x,
                player.y - floorAnchor.y,
                player.z - floorAnchor.z
            )
            return
        }
        if (playerParts.size < 54) return
        val stride = sin(walkClock) * .20f
        val yawRad = Math.toRadians(facingYaw.toDouble()).toFloat()
        val cosYaw = cos(yawRad)
        val sinYaw = sin(yawRad)

        fun place(index: Int, x: Float, y: Float, z: Float,
                  sx: Float, sy: Float, sz: Float, swing: Float = 0f) {
            val worldX = player.x + x * cosYaw + z * sinYaw
            val worldZ = player.z - x * sinYaw + z * cosYaw
            val transform = playerParts[index].transform
            transform.setToScaling(sx, sy, sz)
            transform.rotate(Vector3.Y, facingYaw)
            if (swing != 0f) transform.rotate(Vector3.X, swing)
            transform.setTranslation(worldX, player.y + y, worldZ)
        }

        place(0, 0f, 1.03f, 0f, .36f, .58f, .25f)      // tailored blue coat
        place(1, 0f, 1.08f, .205f, .22f, .43f, .045f)  // ivory shirt panel
        place(2, 0f, 1.72f, .015f, .245f, .30f, .225f) // face
        place(3, 0f, 1.94f, -.015f, .28f, .16f, .25f)  // hair crown
        place(4, 0f, 1.73f, -.17f, .25f, .25f, .12f)  // back hair
        place(5, 0f, 1.83f, .22f, .105f, .17f, .09f)
        place(6, -.135f, 1.82f, .19f, .105f, .15f, .085f)
        place(7, .135f, 1.82f, .19f, .105f, .15f, .085f)
        place(8, -.09f, 1.735f, .222f, .035f, .045f, .018f)
        place(9, .09f, 1.735f, .222f, .035f, .045f, .018f)
        place(10, 0f, 1.43f, 0f, .12f, .13f, .12f)
        place(11, 0f, .96f, -.205f, .48f, .66f, .075f) // cloak behind shoulders
        place(12, -.39f, 1.13f, 0f, .145f, .34f, .15f, stride * 1.7f)
        place(13, .39f, 1.13f, 0f, .145f, .34f, .15f, -stride * 1.7f)
        place(14, -.42f, .78f, .045f, .105f, .12f, .10f, stride)
        place(15, .42f, .78f, .045f, .105f, .12f, .10f, -stride)
        place(16, -.16f, .39f, 0f, .145f, .36f, .16f, -stride * 1.4f)
        place(17, .16f, .39f, 0f, .145f, .36f, .16f, stride * 1.4f)
        place(18, -.16f, .105f, .075f, .16f, .12f, .25f)
        place(19, .16f, .105f, .075f, .16f, .12f, .25f)
        place(20, 0f, .63f, .01f, .38f, .065f, .27f)
        place(21, 0f, .63f, .155f, .07f, .075f, .035f)
        place(22, .25f, .56f, .015f, .12f, .15f, .10f)
        place(23, -.22f, 1.70f, .015f, .09f, .18f, .12f)
        place(24, .22f, 1.70f, .015f, .09f, .18f, .12f)
        // Face: nose, ears, brows and eye highlights add readable depth at close range.
        place(25, 0f, 1.70f, .252f, .045f, .065f, .065f)
        place(26, -.245f, 1.72f, 0f, .055f, .09f, .055f)
        place(27, .245f, 1.72f, 0f, .055f, .09f, .055f)
        place(28, -.09f, 1.795f, .225f, .07f, .022f, .025f)
        place(29, .09f, 1.795f, .225f, .07f, .022f, .025f)
        // Layered swept hair locks rather than a single smooth cap.
        place(30, -.105f, 1.88f, .205f, .075f, .13f, .09f)
        place(31, .105f, 1.87f, .205f, .075f, .14f, .09f)
        place(32, -.17f, 1.78f, -.19f, .08f, .17f, .11f)
        place(33, .17f, 1.78f, -.19f, .08f, .17f, .11f)
        // Layered blue coat, pale trim, fasteners and leather adventurer gear.
        place(34, 0f, 1.43f, .08f, .18f, .075f, .16f)
        place(35, -.13f, 1.28f, .205f, .095f, .23f, .045f, 0f)
        place(36, .13f, 1.28f, .205f, .095f, .23f, .045f, 0f)
        place(37, -.315f, .98f, .12f, .025f, .39f, .035f)
        place(38, .315f, .98f, .12f, .025f, .39f, .035f)
        place(39, 0f, 1.25f, .252f, .025f, .025f, .018f)
        place(40, 0f, 1.12f, .252f, .025f, .025f, .018f)
        place(41, .18f, .69f, .02f, .045f, .25f, .045f, -.22f)
        place(42, .25f, .55f, .105f, .105f, .07f, .025f)
        place(43, -.39f, .89f, .02f, .16f, .065f, .16f, stride * 1.7f)
        place(44, .39f, .89f, .02f, .16f, .065f, .16f, -stride * 1.7f)
        place(45, -.16f, .22f, .025f, .17f, .065f, .18f)
        place(46, .16f, .22f, .025f, .17f, .065f, .18f)
        place(47, 0f, 1.48f, -.245f, .055f, .055f, .035f)
        place(48, -.22f, 1.60f, .11f, .065f, .13f, .08f)
        place(49, .22f, 1.60f, .11f, .065f, .13f, .08f)
        place(50, -.09f, 1.745f, .244f, .012f, .016f, .008f)
        place(51, .09f, 1.745f, .244f, .012f, .016f, .008f)
        place(52, 0f, 1.655f, .243f, .035f, .012f, .012f)
        place(53, 0f, .56f, -.12f, .34f, .11f, .035f)
    }

    private fun updateStick(x:Float,y:Float) {
        stick.set(x-stickCenter.x,y-stickCenter.y)
        if(stick.len2()>stickRadius*stickRadius)stick.setLength(stickRadius)
        stick.scl(1f/stickRadius)
    }
    private fun controlRadius(): Float = (minOf(Gdx.graphics.width, Gdx.graphics.height) * .075f).coerceIn(42f, 62f)

    private fun controlHit(x: Float, y: Float, nx: Float, ny: Float): Boolean {
        val dx = x - Gdx.graphics.width * nx
        val dy = y - Gdx.graphics.height * ny
        val radius = controlRadius() * 1.18f
        return dx * dx + dy * dy <= radius * radius
    }

    private fun updateCamera(w:Int,h:Int) {
        if(w<=0||h<=0)return
        camera.viewportWidth=w.toFloat(); camera.viewportHeight=h.toFloat()
        camera.near=.1f; camera.far=260f
        // Wider third-person framing keeps the complete avatar on screen on
        // landscape phones and prevents the camera from clipping through tall meshes.
        camera.fieldOfView = if (running && moveVelocity.len2() > 1f) 70f else 68f
        val yr=Math.toRadians(yaw.toDouble()).toFloat()
        val pr=Math.toRadians(pitch.toDouble()).toFloat()
        val horizontal=cameraDistance*cos(pr)
        val targetY = player.y + 0.88f
        camera.position.set(player.x+sin(yr)*horizontal,
            targetY+sin(pr)*cameraDistance,player.z+cos(yr)*horizontal)
        camera.lookAt(player.x,targetY,player.z)
        camera.up.set(Vector3.Y); camera.update()
    }

    private fun move(dt: Float) {
        // Touch coordinates are converted to bottom-left origin in the input handler,
        // so positive stick.y already means the player is being pushed forward/up.
        var forward = stick.y
        var strafe = stick.x
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) forward += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) forward -= 1f
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) strafe += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) strafe -= 1f

        val inputVector = Vector2(strafe, forward)
        if (inputVector.len2() > 1f) inputVector.nor()
        val moving = inputVector.len2() > .012f
        val cameraAngle = Math.toRadians(yaw.toDouble()).toFloat()
        val desiredX = (cos(cameraAngle) * inputVector.x - sin(cameraAngle) * inputVector.y)
        val desiredZ = (-sin(cameraAngle) * inputVector.x - cos(cameraAngle) * inputVector.y)
        val speed = if (running) 5.2f else 3.0f
        val airControl = if (grounded) 1f else .58f
        val response = (if (moving) 13f else 17f) * airControl
        moveVelocity.x += (desiredX * speed - moveVelocity.x) * (1f - kotlin.math.exp((-response * dt).toDouble()).toFloat())
        moveVelocity.y += (desiredZ * speed - moveVelocity.y) * (1f - kotlin.math.exp((-response * dt).toDouble()).toFloat())
        if (!moving && moveVelocity.len2() < .0025f) moveVelocity.setZero()

        if (moving) {
            walkClock += dt * (if (running) 13f else 8f)
            facingYaw = Math.toDegrees(kotlin.math.atan2(desiredX.toDouble(), desiredZ.toDouble())).toFloat()
        } else {
            walkClock *= kotlin.math.exp((-8f * dt).toDouble()).toFloat()
        }
        val desiredClip = if (moving) playerWalkAnimationId ?: playerIdleAnimationId
            else playerIdleAnimationId
        if (desiredClip != null && desiredClip != playerActiveAnimationId) {
            playerCharacterScene?.animationController?.setAnimation(desiredClip, -1)
            playerActiveAnimationId = desiredClip
        }

        // Collision chunks must exist before the physics step; physics owns gravity, jumping
        // (buffer + coyote time), ground contact and collisions (see physics/PhysicsWorld.kt).
        terrain.update(player)
        val body = physics.player
        body.moveX = moveVelocity.x
        body.moveZ = moveVelocity.y
        if (jumpRequested) body.requestJump()
        jumpRequested = false
        physics.update(dt)
        player.set(body.x, body.y, body.z)
        grounded = body.grounded
        verticalSpeed = body.vy
        moveVelocity.set(body.vx, body.vz) // zeroed against walls so the velocity smoothing does not push into them
        terrain.update(player)
        physicsProps.sync()
        syncPlayer()
    }

    private fun interact() {
        val npcDialogue = npcSystem.talkNearest(player)
        if (npcDialogue != null) {
            if (npcDialogue.first.startsWith("Gisu")) {
                shopVisible = true
                dialogueVisible = false
                notify("Gisu: Welcome! Spend your gold wisely.")
                return
            }
            dialogueSpeaker = npcDialogue.first
            dialogueText = npcDialogue.second
            dialogueVisible = true
            notify(npcDialogue.first + " is talking.")
            noticeTime = 12f
            return
        }
        val p=Vector2(player.x,player.z)
        val chestIndex=chests.indices.firstOrNull{it !in openedChests && p.dst2(chests[it])<8f}
        if(chestIndex!=null){
            openedChests.add(chestIndex);potionCount++;gold+=10;awardExperience(20)
            notify("Hidden chest opened! +1 potion, +10 gold, +20 XP.")
            rebuildCrystals();saveGame();return
        }
        val flowerIndex=moonflowers.indices.firstOrNull{it !in collectedFlowers && p.dst2(moonflowers[it])<8f}
        if(flowerIndex!=null){
            collectedFlowers.add(flowerIndex);gold+=5;awardExperience(8)
            notify("Moonflower gathered · +5 gold · discovered "+collectedFlowers.size+"/3")
            rebuildCrystals();saveGame();return
        }
        val runeIndex=runestones.indices.firstOrNull{it !in collectedRunes && p.dst2(runestones[it])<8f}
        if(runeIndex!=null){
            collectedRunes.add(runeIndex);mana=(mana+18f).coerceAtMost(100f);gold+=7;awardExperience(12)
            notify("Ancient runestone discovered · +7 gold · "+collectedRunes.size+"/3")
            rebuildCrystals();saveGame();return
        }
        if(p.dst2(0f,-11f)<12f){
            notify("An old shrine stands among the valley ruins. Its symbols respond faintly to mana.")
            return
        }
        val nearest=crystals.indices.filter{it !in collected}.minByOrNull{p.dst2(crystals[it])}
        if(nearest!=null&&p.dst2(crystals[nearest])<8f){
            collected.add(nearest);mana=(mana+12f).coerceAtMost(100f);awardExperience(15)
            if (collected.size >= 3 && !firstStepsCompleted) {
                firstStepsCompleted = true
                potionCount++
                gold += 25
                awardExperience(50)
                notify("Quest complete: The First Steps • +50 XP • +1 potion • +25 gold")
            } else {
                notify("Aether Crystal collected: "+collected.size+"/6  •  +15 XP")
            }
            rebuildCrystals();saveGame()
        }else notify("Nothing nearby. Explore the valley.")
    }

    private fun buyShopPotion() {
        if (gold < 20) { notify("Not enough gold. A potion costs 20."); return }
        gold -= 20
        potionCount = (potionCount + 1).coerceAtMost(99)
        saveGame()
        notify("Restoration potion purchased • -20 gold")
    }

    private fun buyShopEther() {
        if (gold < 15) { notify("Not enough gold. An ether costs 15."); return }
        if (mana >= 99f) { notify("Your mana is already full."); return }
        gold -= 15
        mana = (mana + 35f).coerceAtMost(100f)
        saveGame()
        notify("Ether purchased and used • +35 MP • -15 gold")
    }

    private fun castBolt() {
        val direction = Vector3(sin(Math.toRadians(yaw.toDouble())).toFloat(), 0f, -cos(Math.toRadians(yaw.toDouble())).toFloat())
        combat.mana = mana
        combat.castBolt(player, direction)
        mana = combat.mana
        notify(combat.lastMessage)
    }

    private fun castWard() {
        if(spellCooldown>0f||mana<20f){notify(if(mana<20f)"Not enough mana." else "Aether is recharging.");return}
        mana-=20f;combat.mana=mana;spellCooldown=2.4f;wardTime=1.5f;notify("Aether Ward activated • protective barrier")
    }
    private fun castPulse() {
        if(spellCooldown>0f||mana<30f){notify(if(mana<30f)"Not enough mana." else "Aether is recharging.");return}
        mana-=30f;combat.mana=mana;spellCooldown=2.8f;pulseTime=.9f
        physics.applyRadialImpulse(player.x, player.y + .8f, player.z, 7f, 14f) // launches nearby pumpkins, nudges boulders
        val p=Vector2(player.x,player.z);var count=0
        crystals.indices.filter{it !in collected}.forEach{i->
            if(p.dst2(crystals[i])<36f){collected.add(i);count++}
        }
        if(count>0){awardExperience(count*15);mana=(mana+count*4f).coerceAtMost(100f);rebuildCrystals();saveGame()}
        notify(if(count>0)"Aether Pulse resonated with "+count+" crystal(s)." else "Aether Pulse released. The air shimmers.")
    }
    private fun usePotion() {
        if(potionCount<=0){notify("No restoration potions left.");return}
        if(health>=100f){notify("Health is already full.");return}
        potionCount--;health=(health+35f).coerceAtMost(100f);notify("Restoration potion used.")
    }
    private fun notify(text:String){notice=text;noticeTime=3.5f}

    /** Exploration and combat grant experience; progression never depends on quests. */
    private fun awardExperience(amount: Int) {
        if (amount <= 0) return
        xp = (xp + amount).coerceAtMost(2_000_000_000)
        while (level < 99 && xp >= level * 100) level++
    }
    private fun saveGame(){
        LocalSave.store(SaveData(
            playerX=player.x,playerZ=player.z,mana=mana,
            collectedSeeds=collected.size,
            health=health,potions=potionCount,experience=xp,level=level,dayClock=dayClock,
            herbsCollected=collectedFlowers.size,runesCollected=collectedRunes.size,
            
            openedChests=openedChests.fold(0){mask,i->mask or (1 shl i)},
            gold=gold
        ))
    }
    
    override fun render(delta:Float) {
        val dt=delta.coerceIn(0f,.05f)
        move(dt)
        combat.mana = mana
        combat.update(dt, player)
        mana = combat.mana
        val newDefeats = (combat.defeated - lastCombatDefeated).coerceAtLeast(0)
        if (newDefeats > 0) { awardExperience(newDefeats * 25); gold += newDefeats * 8 }
        lastCombatDefeated = combat.defeated
        npcSystem.update(dt, player)
        val area = when {
            abs(player.x) > 20f || abs(player.z) > 18f -> "ruins"
            player.x in -12f..12f && player.z in -13f..14f -> "village"
            dayClock % 90f > 62f -> "night"
            else -> "forest"
        }
        audio.setArea(area)
        spellCooldown=(spellCooldown-dt).coerceAtLeast(0f)
        wardTime=(wardTime-dt).coerceAtLeast(0f)
        pulseTime=(pulseTime-dt).coerceAtLeast(0f)
        dayClock+=dt;autosave+=dt;noticeTime-=dt
        if (noticeTime <= 0f) dialogueVisible = false
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        if(autosave>18f){autosave=0f;saveGame()}
        environmentCycle.update(dt, dayClock)
        val sky = environmentCycle.skyColor()
        Gdx.gl.glClearColor(sky.r, sky.g, sky.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        updateCamera(Gdx.graphics.width,Gdx.graphics.height)
        models.begin(camera)
        terrain.render(models,env)
        townDistrict.render(models, env, player.x, player.z)
        props.forEach{models.render(it,env)}
        physicsProps.render(models, env, player.x, player.z)
        natureAssets.forEach { group -> group.instances.forEach { models.render(it, env) } }
        playerParts.forEach{models.render(it,env)}
        playerCharacterScene?.let { scene ->
            scene.animationController?.update(dt)
            if (playerActiveAnimationId == null) updateProceduralPlayerRig()
            models.render(scene, env)
        }
        npcSystem.render(models, env)
        combat.render(models, env)
        models.end()
        drawHud()
    }

    private fun drawHud() {
        val daylight=.5f+.5f*sin(dayClock/45f)
        val weather = environmentCycle.weatherLabel()
        val w=Gdx.graphics.width.toFloat();val h=Gdx.graphics.height.toFloat()
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapes.projectionMatrix.setToOrtho2D(0f,0f,w,h)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(.025f,.045f,.075f,.82f);shapes.rect(12f,h-76f,260f,62f)
        shapes.color=Color(.18f,.72f,.48f,1f);shapes.rect(24f,h-42f,150f*health/100f,7f)
        shapes.color=Color(.12f,.58f,.9f,1f);shapes.rect(24f,h-59f,150f*combat.mana/100f,7f)

        // Persistent quest tracker and compact radar, styled to remain readable over 3D scenery.
        shapes.color = Color(.018f,.035f,.06f,.78f)
        shapes.rect(w*.69f,h*.785f,w*.285f,h*.135f)
        shapes.color = Color(.22f,.62f,.78f,.95f)
        shapes.rect(w*.69f,h*.915f,w*.285f,3f)
        shapes.color = Color(.025f,.055f,.075f,.88f)
        shapes.rect(w*.825f,h*.785f,w*.15f,h*.135f)
        shapes.color = Color(.24f,.42f,.35f,.95f)
        shapes.rect(w*.835f,h*.795f,w*.13f,h*.115f)
        shapes.color = Color(.48f,.62f,.48f,.95f)
        shapes.rect(w*.895f,h*.795f,2f,h*.115f)
        shapes.rect(w*.835f,h*.85f,w*.13f,2f)
        shapes.color = Color(.95f,.82f,.48f,1f)
        shapes.circle(w*.895f,h*.85f,4f)
        shapes.color = Color(.3f,.85f,1f,1f)
        val radarX = (w*.895f + player.x*.0022f*w).coerceIn(w*.84f,w*.96f)
        val radarY = (h*.85f - player.z*.0018f*h).coerceIn(h*.80f,h*.90f)
        shapes.circle(radarX,radarY,3.5f)
        stickRadius = (minOf(w, h) * .12f).coerceIn(66f, 104f)
        val stickX = w * .145f
        val stickY = h * .19f
        shapes.color = Color(.025f,.045f,.075f,.48f); shapes.circle(stickX, stickY, stickRadius + 15f)
        shapes.color = Color(.16f,.31f,.39f,.72f); shapes.circle(stickX, stickY, stickRadius)
        shapes.color = Color(.42f,.78f,.88f,.95f)
        shapes.circle(stickX + stick.x * stickRadius, stickY + stick.y * stickRadius, stickRadius * .38f)
        val cr = controlRadius()
        action(w*.91f,h*.17f,cr,"JUMP")
        action(w*.77f,h*.17f,cr,"RUN")
        action(w*.63f,h*.17f,cr,"TALK")
        action(w*.91f,h*.37f,cr,"WARD")
        action(w*.77f,h*.37f,cr,"BOLT")
        action(w*.63f,h*.37f,cr,"POTION")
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
        if (shopVisible) {
            shapes.color = Color(.012f,.025f,.045f,.96f)
            shapes.rect(w*.25f,h*.24f,w*.5f,h*.5f)
            shapes.color = Color(.28f,.72f,.9f,1f)
            shapes.rect(w*.25f,h*.74f,w*.5f,3f)
            shapes.color = Color(.10f,.20f,.27f,.98f)
            shapes.rect(w*.31f,h*.39f,w*.38f,h*.10f)
            shapes.rect(w*.31f,h*.27f,w*.38f,h*.10f)
        }
        if (dialogueVisible) {
            shapes.color = Color(.018f,.035f,.065f,.94f)
            shapes.rect(w*.22f,h*.055f,w*.56f,h*.16f)
            shapes.color = Color(.28f,.72f,.9f,1f)
            shapes.rect(w*.22f,h*.205f,w*.56f,3f)
        }
        shapes.end()
        hud.projectionMatrix.setToOrtho2D(0f,0f,w,h);hud.begin()
        // Scale typography with the short screen edge: fixed-size labels were too small on high-resolution phones.
        val uiScale = (minOf(w, h) / 720f).coerceIn(1f, 1.65f)
        font.color=Color.WHITE;font.data.setScale(1.22f * uiScale)
        font.draw(hud,"LV "+level+"   AETHER VALLEY   •   "+(if(daylight>.5f)"DAY" else "NIGHT")+"   •   "+weather,24f,h-20f)
        font.data.setScale(.86f * uiScale)
        font.color = Color(.55f,.84f,1f,1f)
        font.draw(hud,"QUEST · THE FIRST STEPS",w*.705f,h*.895f)
        font.color = Color.WHITE
        font.draw(hud,if(firstStepsCompleted)"Quest complete!" else "Gather 3 Aether Crystals",w*.705f,h*.865f)
        font.color = Color(.88f,.82f,.65f,1f)
        font.draw(hud,if(firstStepsCompleted)"Reward claimed" else collected.size.coerceAtMost(3).toString()+"/3 found",w*.705f,h*.835f)
        font.color = Color(.78f,.88f,.8f,1f)
        font.draw(hud,"TOWN RADAR",w*.835f,h*.92f)
        font.data.setScale(.92f * uiScale);font.draw(hud,"HP",24f,h-32f);font.draw(hud,"MP",24f,h-49f)
        font.data.setScale(.7f); font.draw(hud,"WISPS "+combat.defeated+" defeated",24f,h-84f)
        font.draw(hud,"NPCs "+npcSystem.totalCount,24f,h-99f)
        npcSystem.nearestPrompt(player)?.let { nearby ->
            font.color = Color(.98f,.84f,.55f,1f); font.data.setScale(.82f * uiScale)
            font.draw(hud,"TALK  ·  "+nearby,24f,h-134f)
        }
        font.draw(hud,"AETHER "+collected.size+"/6",24f,h-68f)
        font.data.setScale(.82f * uiScale)
        font.draw(hud,"BAG",w*.79f,h*.94f);font.draw(hud,"MAP",w*.67f,h*.94f)
        font.color=Color(.72f,.88f,.78f,1f);font.data.setScale(.86f * uiScale)
        font.draw(hud,"FREE EXPLORATION · MOONFLOWERS "+collectedFlowers.size+"/3 · RUNESTONES "+collectedRunes.size+"/3",24f,h-116f)
        font.color=Color.WHITE
        if(inventoryVisible){
            font.color=Color(.95f,.91f,.78f,1f);font.data.setScale(1.05f)
            font.draw(hud,"ADVENTURER'S SATCHEL",w*.35f,h*.67f)
            font.data.setScale(.9f);font.color=Color.WHITE
            font.draw(hud,"Aether Crystals: "+collected.size+"/6",w*.35f,h*.61f)
            font.draw(hud,"Restoration Potions: "+potionCount,w*.35f,h*.56f)
            font.draw(hud,"Gold: "+gold,w*.35f,h*.535f)
            font.draw(hud,"Experience: "+xp+"   •   Level: "+level,w*.35f,h*.51f)
            font.draw(hud,"Mana: "+mana.toInt()+"/100",w*.35f,h*.46f)
            font.draw(hud,"Moonflowers: "+collectedFlowers.size+"/3",w*.35f,h*.42f)
            font.draw(hud,"Runestones: "+collectedRunes.size+"/3",w*.35f,h*.38f)
            font.color=Color(.65f,.78f,.85f,1f);font.data.setScale(.82f * uiScale)
            font.draw(hud,"Tap the satchel icon to close",w*.35f,h*.36f)
        }
        if(mapVisible){
            font.color=Color.WHITE;font.data.setScale(.82f * uiScale)
            font.draw(hud,"VALLEY MAP",w*.79f,h*.89f)
            font.draw(hud,"You are the gold marker",w*.78f,h*.585f)
        }
        if (shopVisible) {
            font.color = Color(.55f,.84f,1f,1f); font.data.setScale(1.05f)
            font.draw(hud,"GISU'S TRAVELING SHOP",w*.34f,h*.69f)
            font.color = Color(.95f,.72f,.62f,1f); font.data.setScale(.75f)
            font.draw(hud,"X",w*.715f,h*.715f)
            font.color = Color(.96f,.84f,.56f,1f); font.data.setScale(.82f)
            font.draw(hud,"Gold: "+gold,w*.42f,h*.63f)
            font.color = Color.WHITE; font.data.setScale(.78f)
            font.draw(hud,"Restoration Potion  •  20 G",w*.34f,h*.445f)
            font.draw(hud,"Ether (+35 MP)  •  15 G",w*.34f,h*.325f)
            font.color = Color(.7f,.78f,.86f,1f); font.data.setScale(.62f)
            font.draw(hud,"Tap an item to purchase  •  Tap upper-right to close",w*.30f,h*.22f)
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
        font.color=Color(.78f,.83f,.9f,1f);font.data.setScale(.82f * uiScale)
        font.draw(hud,"E: interact  Q: ward  F: pulse  I: inventory  M: map  •  BACK: menu",18f,18f)
        hud.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }
    private fun action(x: Float, y: Float, radius: Float, label: String) {
        shapes.color = Color(.035f,.09f,.14f,.78f)
        shapes.circle(x, y, radius + 5f)
        shapes.color = when (label) {
            "JUMP" -> Color(.18f,.48f,.62f,.94f)
            "RUN" -> Color(.22f,.38f,.55f,.94f)
            "TALK" -> Color(.32f,.43f,.34f,.94f)
            "WARD" -> Color(.16f,.39f,.66f,.94f)
            "BOLT" -> Color(.24f,.31f,.66f,.94f)
            else -> Color(.52f,.31f,.22f,.94f)
        }
        shapes.circle(x, y, radius)
    }

    override fun resize(width:Int,height:Int)=updateCamera(width,height)
    override fun pause(){saveGame()}
    override fun resume(){Gdx.input.inputProcessor=input}
    override fun hide(){dispose()}
    override fun dispose(){
        if(disposed)return
        disposed=true;saveGame();audio.dispose();models.dispose();hud.dispose();shapes.dispose();font.dispose()
        playerModels.forEach{it.dispose()};propsModels.forEach{it.dispose()};terrain.dispose();combat.dispose();physicsProps.dispose()
        playerCharacterAsset?.dispose(); playerCharacterAsset = null; playerCharacterScene = null
        townDistrict.dispose()
        npcSystem.dispose()
        natureAssets.forEach { it.asset.dispose() }; natureAssets.clear()
    }
}

/** Physics group of the permanent village colliders; chunk groups are packed (cx, cz) pairs and can never equal this. */
private const val VILLAGE_STATIC_GROUP = Int.MIN_VALUE

private class Terrain(private val builder:ModelBuilder,private val usage:Long,private val physics:PhysicsWorld){
    private data class Chunk(val objects:MutableList<ModelInstance>,val blockers:MutableList<Pair<Vector2,Float>>)
    private val chunks=mutableMapOf<Long,Chunk>()
    private val models=mutableListOf<Model>()
    private val textures=mutableListOf<Texture>()
    private val size=28f
    private var lastCx=Int.MIN_VALUE
    private var lastCz=Int.MIN_VALUE

    init {
        // Houses and shrine (same footprint as the legacy blocked() check).
        listOf(Vector2(8f,8f),Vector2(-8f,10f),Vector2(0f,-11f)).forEach{physics.addCylinder(VILLAGE_STATIC_GROUP,it.x,it.y,2.28f,0f,4f)}
    }

    fun loadTextures() {
        if (models.isNotEmpty()) return
        val names = listOf("grass", "bark", "leaves", "stone", "dirt", "sand", "crystal", "roof")
        names.forEach { name ->
            val texture = Texture(Gdx.files.internal("textures/$name.png"), true)
            texture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat)
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
            textures.add(texture)
        }
        fun material(index: Int) = Material(TextureAttribute.createDiffuse(textures[index]))
        models.add(builder.createBox(1f,.35f,1f,material(0),usage))
        models.add(builder.createBox(.42f,1.8f,.42f,material(1),usage))
        models.add(builder.createSphere(2.2f,2.2f,2.2f,16,16,material(2),usage))
        models.add(builder.createBox(.9f,.7f,.8f,material(3),usage))
        models.add(builder.createBox(2.5f,.16f,2.5f,material(4),usage))
        models.add(builder.createSphere(1.25f,1.25f,1.25f,14,14,material(2),usage))
        models.add(builder.createBox(.55f,.18f,.55f,material(5),usage))
        models.add(builder.createSphere(.42f,.42f,.42f,12,12,material(6),usage))
    }
    fun update(p:Vector3){
        val cx=floor(p.x/size).toInt();val cz=floor(p.z/size).toInt()
        if(cx==lastCx&&cz==lastCz)return // same chunk as last time: nothing to load or unload
        lastCx=cx;lastCz=cz
        val keep=mutableSetOf<Long>()
        for(x in cx-2..cx+2)for(z in cz-2..cz+2){
            val k=key(x,z);keep.add(k)
            if(k !in chunks){val chunk=build(x,z);chunks[k]=chunk;registerColliders(x,z,chunk)}
        }
        val it=chunks.keys.iterator()
        while(it.hasNext()){val k=it.next();if(k !in keep){it.remove();physics.removeGroup(chunkGroup((k shr 32).toInt(),k.toInt()))}}
    }
    private fun chunkGroup(cx:Int,cz:Int)=((cx and 0xffff) shl 16) or (cz and 0xffff)
    private fun registerColliders(cx:Int,cz:Int,chunk:Chunk){
        val group=chunkGroup(cx,cz)
        for((center,r) in chunk.blockers){
            // Trees (r > 0.9) are tall walls; rocks are 0.7 m high, so a jump can land on top of them.
            physics.addCylinder(group,center.x,center.y,r,0f,if(r>.9f)3f else .7f)
        }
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
                // Layered crowns break the old single-perfect-sphere silhouette.
                // Slightly varied scale and offset create a fuller, irregular canopy.
                objects.add(ModelInstance(models[1]).apply {
                    transform.setToScaling(.82f, 1.12f, .82f)
                    transform.setTranslation(x, .92f, z)
                })
                objects.add(ModelInstance(models[2]).apply {
                    transform.setToScaling(.82f, .88f, .82f)
                    transform.setTranslation(x, 2.72f, z)
                })
                objects.add(ModelInstance(models[2]).apply {
                    transform.setToScaling(.56f, .61f, .58f)
                    transform.setTranslation(x - .82f, 2.55f, z + .28f)
                })
                objects.add(ModelInstance(models[2]).apply {
                    transform.setToScaling(.60f, .64f, .57f)
                    transform.setTranslation(x + .76f, 2.62f, z - .22f)
                })
                blockers.add(Vector2(x,z) to 1.05f)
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