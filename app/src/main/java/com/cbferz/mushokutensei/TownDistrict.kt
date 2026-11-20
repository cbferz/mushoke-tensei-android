package com.cbferz.mushokutensei

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.Vector3
import com.cbferz.mushokutensei.physics.PhysicsWorld

/**
 * A compact, hand-built fantasy town district. All geometry is generated locally:
 * no network downloads, external scene loaders, or per-frame allocations are needed.
 */
internal class TownDistrict(
    private val builder: ModelBuilder,
    private val usage: Long,
    private val physics: PhysicsWorld
) {
    private val models = mutableListOf<Model>()
    private val instances = mutableListOf<ModelInstance>()
    private var built = false
    private val translationScratch = Vector3()

    private fun box(w: Float, h: Float, d: Float, color: Color): Model =
        builder.createBox(w, h, d, Material(ColorAttribute.createDiffuse(color)), usage).also(models::add)

    private fun cylinder(diameter: Float, height: Float, color: Color, sides: Int = 16): Model =
        builder.createCylinder(diameter, height, diameter, sides,
            Material(ColorAttribute.createDiffuse(color)), usage).also(models::add)

    private fun place(model: Model, x: Float, y: Float, z: Float,
                      sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
                      yaw: Float = 0f, tiltZ: Float = 0f) {
        instances.add(ModelInstance(model).apply {
            transform.setToScaling(sx, sy, sz)
            if (yaw != 0f) transform.rotate(Vector3.Y, yaw)
            if (tiltZ != 0f) transform.rotate(Vector3.Z, tiltZ)
            transform.setTranslation(x, y, z)
        })
    }

    fun build() {
        if (built) return
        built = true
        // Static collision volumes keep the player out of solid town structures.
        houseCollision.forEach { (x, z, radius) ->
            physics.addCylinder(COLLISION_GROUP, x, z, radius, 0f, 4.8f)
        }
        listOf(
            Triple(0f, 0f, 2.75f), Triple(-6.5f, -5.5f, 1.45f),
            Triple(6.5f, -5.5f, 1.45f), Triple(-6.5f, 5.5f, 1.45f),
            Triple(6.5f, 5.5f, 1.45f)
        ).forEach { (x, z, radius) ->
            physics.addCylinder(COLLISION_GROUP, x, z, radius, 0f, 2.8f)
        }
        physics.addCylinder(COLLISION_GROUP, 0f, -55f, 13.5f, 0f, 11f)

        val stone = Color(.48f, .49f, .48f, 1f)
        val lightStone = Color(.66f, .62f, .53f, 1f)
        val darkStone = Color(.29f, .32f, .35f, 1f)
        val timber = Color(.29f, .17f, .10f, 1f)
        val timberLight = Color(.48f, .30f, .16f, 1f)
        val plaster = Color(.77f, .66f, .49f, 1f)
        val plasterCool = Color(.62f, .68f, .66f, 1f)
        val roof = Color(.34f, .16f, .16f, 1f)
        val roofLight = Color(.48f, .23f, .19f, 1f)
        val water = Color(.12f, .55f, .68f, 1f)
        val brass = Color(.78f, .58f, .25f, 1f)
        val canvasRed = Color(.58f, .19f, .16f, 1f)
        val canvasCream = Color(.88f, .76f, .54f, 1f)
        val tile = box(1.92f, .12f, 1.92f, stone)
        val tileLight = box(1.92f, .13f, 1.92f, lightStone)

        // A paved market square around the fountain, leaving the main paths open.
        for (x in -4..4) for (z in -4..4) {
            if (x == 0 && z == 0) continue
            val model = if ((x + z) % 4 == 0) tileLight else tile
            place(model, x * 2f, -.12f, z * 2f)
        }

        // Tiered public fountain with a central water column and a raised rim.
        val fountainBase = cylinder(5.6f, .42f, darkStone, 24)
        val fountainRim = cylinder(4.9f, .42f, lightStone, 24)
        val fountainWater = cylinder(3.9f, .12f, water, 24)
        val fountainStem = cylinder(.62f, 1.45f, stone, 12)
        val fountainBowl = cylinder(2.15f, .28f, lightStone, 20)
        place(fountainBase, 0f, .05f, 0f)
        place(fountainRim, 0f, .42f, 0f)
        place(fountainWater, 0f, .64f, 0f)
        place(fountainStem, 0f, 1.38f, 0f)
        place(fountainBowl, 0f, 2.08f, 0f)
        place(fountainWater, 0f, 2.25f, 0f, .42f, .18f, .42f)

        // Timber market stalls: counters, four legs, canopy and striped awnings.
        val leg = box(.18f, 1.65f, .18f, timber)
        val counter = box(2.5f, .22f, 1.25f, timberLight)
        val canopy = box(2.9f, .16f, 1.7f, canvasRed)
        val canopyCream = box(.72f, .17f, 1.72f, canvasCream)
        val goods = listOf(
            cylinder(.42f, .48f, Color(.72f,.30f,.12f,1f), 10),
            cylinder(.38f, .42f, Color(.84f,.66f,.25f,1f), 10),
            cylinder(.34f, .36f, Color(.30f,.58f,.32f,1f), 10)
        )
        val stallPositions = listOf(Vector3(-6.5f,0f,-5.5f), Vector3(6.5f,0f,-5.5f),
            Vector3(-6.5f,0f,5.5f), Vector3(6.5f,0f,5.5f))
        stallPositions.forEachIndexed { index, p ->
            val angle = if (index % 2 == 0) 0f else 90f
            for (dx in listOf(-1.08f, 1.08f)) for (dz in listOf(-.48f, .48f)) {
                place(leg, p.x + dx, .82f, p.z + dz, yaw = angle)
            }
            place(counter, p.x, 1.48f, p.z, yaw = angle)
            place(canopy, p.x, 2.42f, p.z, yaw = angle)
            place(canopyCream, p.x - .72f, 2.43f, p.z, yaw = angle)
            place(canopyCream, p.x + .72f, 2.43f, p.z, yaw = angle)
            goods.forEachIndexed { i, model -> place(model, p.x - .55f + i * .55f, 1.82f, p.z) }
        }

        // Compact medieval houses with visible timber framing, shutters and steep roofs.
        val wallA = box(5.4f, 3.5f, 4.6f, plaster)
        val wallB = box(5.0f, 3.2f, 4.3f, plasterCool)
        val roofPanel = box(3.35f, .28f, 5.0f, roof)
        val roofPanelLight = box(3.35f, .28f, 5.0f, roofLight)
        val beam = box(.22f, 3.45f, .24f, timber)
        val crossBeam = box(5.5f, .2f, .22f, timber)
        val window = box(.72f, 1.0f, .12f, darkStone)
        val door = box(1.05f, 2.05f, .16f, timber)
        val doorFrame = box(1.35f, 2.35f, .18f, brass)
        val houseSpecs = listOf(
            floatArrayOf(-15f, 0f, -1f, 0f), floatArrayOf(15f, 0f, -1f, 180f),
            floatArrayOf(-15f, 0f, 14f, 0f), floatArrayOf(15f, 0f, 14f, 180f),
            floatArrayOf(-25f, 0f, -12f, 0f), floatArrayOf(25f, 0f, -12f, 180f)
        )
        houseSpecs.forEachIndexed { i, a ->
            val x = a[0]; val z = a[2]; val yaw = a[3]
            val wall = if (i % 2 == 0) wallA else wallB
            place(wall, x, 1.75f, z, yaw = yaw)
            place(roofPanel, x - 1.48f, 3.62f, z, yaw = yaw, tiltZ = 28f)
            place(roofPanelLight, x + 1.48f, 3.62f, z, yaw = yaw, tiltZ = -28f)
            for (dx in listOf(-2.48f, 2.48f)) place(beam, x + dx, 1.75f, z - 2.34f, yaw = yaw)
            place(crossBeam, x, 3.25f, z - 2.38f, yaw = yaw)
            place(doorFrame, x, 1.05f, z - 2.39f, yaw = yaw)
            place(door, x, 1.02f, z - 2.49f, yaw = yaw)
            place(window, x - 1.55f, 2.05f, z - 2.42f, yaw = yaw)
            place(window, x + 1.55f, 2.05f, z - 2.42f, yaw = yaw)
        }

        // A distant fortified keep gives the player a clear landmark on the main road.
        val keepWall = box(23f, 10f, 3f, darkStone)
        val keepGate = box(5f, 6.8f, .8f, timber)
        val tower = cylinder(5.2f, 14f, stone, 12)
        val towerCap = cylinder(6.2f, 2.2f, roof, 12)
        val merlon = box(1.5f, 1.3f, 1.4f, lightStone)
        place(keepWall, 0f, 5f, -55f)
        place(keepGate, 0f, 3.4f, -53.0f)
        for (x in -10..10 step 3) place(merlon, x.toFloat(), 10.5f, -55f)
        for (x in listOf(-12f, 12f)) {
            place(tower, x, 7f, -55f)
            place(towerCap, x, 15f, -55f)
        }
        val keepCore = box(12f, 12f, 10f, plasterCool)
        place(keepCore, 0f, 6f, -62f)
        val keepRoof = cylinder(8f, 5f, roof, 4)
        place(keepRoof, 0f, 14.2f, -62f, yaw = 45f)

        // Warm street lanterns, timber posts, benches and barrels.
        val post = cylinder(.22f, 3.4f, timber, 8)
        val lantern = cylinder(.62f, .75f, brass, 8)
        val glow = cylinder(.36f, .52f, Color(1f,.72f,.32f,1f), 8)
        val benchSeat = box(1.9f, .18f, .55f, timberLight)
        val benchLeg = box(.18f, .62f, .18f, timber)
        val barrel = cylinder(.8f, 1.0f, timberLight, 10)
        val hoop = cylinder(.86f, .12f, brass, 10)
        listOf(Vector3(-11f,0f,-9f), Vector3(11f,0f,-9f), Vector3(-11f,0f,9f), Vector3(11f,0f,9f),
            Vector3(-20f,0f,8f), Vector3(20f,0f,8f)).forEach { p ->
            place(post, p.x, 1.7f, p.z)
            place(lantern, p.x, 3.15f, p.z)
            place(glow, p.x, 3.15f, p.z)
        }
        for (x in listOf(-4.5f, 4.5f)) {
            place(benchSeat, x, .62f, 9f)
            place(benchLeg, x - .65f, .31f, 9f)
            place(benchLeg, x + .65f, .31f, 9f)
        }
        listOf(Vector3(-8f,0f,-7f), Vector3(8f,0f,-7f), Vector3(-18f,0f,4f), Vector3(18f,0f,4f)).forEach { p ->
            place(barrel, p.x, .5f, p.z)
            place(hoop, p.x, .32f, p.z)
            place(hoop, p.x, .72f, p.z)
        }
    }

    fun render(batch: ModelBatch, environment: Environment, playerX: Float, playerZ: Float) {
        // The keep is intentionally distant; nearby town props remain visible without extra draw work.
        instances.forEach { instance ->
            val position = instance.transform.getTranslation(translationScratch)
            val dx = position.x - playerX
            val dz = position.z - playerZ
            if (dx * dx + dz * dz <= 105f * 105f) batch.render(instance, environment)
        }
    }

    fun dispose() {
        instances.clear()
        physics.removeGroup(COLLISION_GROUP)
        models.forEach { it.dispose() }
        models.clear()
        built = false
    }
}

private val houseCollision = listOf(
    Triple(-15f, -1f, 3.2f), Triple(15f, -1f, 3.2f),
    Triple(-15f, 14f, 3.0f), Triple(15f, 14f, 3.0f),
    Triple(-25f, -12f, 3.0f), Triple(25f, -12f, 3.0f)
)

private const val COLLISION_GROUP = Int.MIN_VALUE + 1
