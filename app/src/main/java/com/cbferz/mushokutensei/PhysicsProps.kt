package com.cbferz.mushokutensei

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Quaternion
import com.badlogic.gdx.math.Vector3
import com.cbferz.mushokutensei.physics.PhysicsWorld
import com.cbferz.mushokutensei.physics.SphereBody

/**
 * Pushable, rollable world objects (pumpkins, boulders) driven by [PhysicsWorld]. They exist so the
 * physics is visible and playable: walk into them, jump over them, blast them with Aether Pulse.
 *
 * Each prop is a body sphere plus a few contrasting bumps/stems, otherwise a plain coloured ball
 * would look like it is not rotating when it rolls.
 */
internal class PhysicsProps(
    private val physics: PhysicsWorld,
    private val builder: ModelBuilder,
    private val usage: Long
) {
    /** [offsets] are x, y, z (in unit-sphere space) and a uniform scale for each decoration part. */
    private class Prop(val body: SphereBody, val parts: List<ModelInstance>, val offsets: List<FloatArray>)

    private val props = ArrayList<Prop>()
    private val models = ArrayList<Model>()
    private val base = Matrix4()
    private val position = Vector3()
    private val rotation = Quaternion()
    private var populated = false

    val count: Int get() = props.size

    fun populate() {
        if (populated) return
        populated = true
        val unitSphere = { color: Color -> sphere(color) }
        val pumpkinBody = unitSphere(Color(.95f, .5f, .12f, 1f))
        val pumpkinRib = unitSphere(Color(.78f, .34f, .07f, 1f))
        val stem = box(.2f, .34f, .2f, Color(.2f, .45f, .16f, 1f))
        val rockBody = unitSphere(Color(.46f, .49f, .54f, 1f))
        val rockBumpLight = unitSphere(Color(.62f, .65f, .68f, 1f))
        val rockBumpDark = unitSphere(Color(.3f, .32f, .37f, 1f))

        val pumpkins = listOf(
            floatArrayOf(2.5f, 2.0f), floatArrayOf(-2.2f, 3.0f), floatArrayOf(4.0f, -2.0f),
            floatArrayOf(-3.5f, -2.5f), floatArrayOf(1.5f, 4.6f), floatArrayOf(-5.5f, 6.5f)
        )
        pumpkins.forEach { p ->
            val body = physics.addSphere(SphereBody(p[0], .8f, p[1], PUMPKIN_RADIUS, 3f)).also {
                it.buoyancy = 1.6f
                it.restitution = .5f
            }
            props.add(
                Prop(
                    body,
                    listOf(ModelInstance(pumpkinBody), ModelInstance(stem), ModelInstance(pumpkinRib), ModelInstance(pumpkinRib), ModelInstance(pumpkinRib)),
                    listOf(
                        floatArrayOf(0f, 0f, 0f, 1f),
                        floatArrayOf(0f, 1.02f, 0f, 1f),
                        floatArrayOf(.96f, 0f, 0f, .32f),
                        floatArrayOf(-.48f, 0f, .83f, .32f),
                        floatArrayOf(-.48f, 0f, -.83f, .32f)
                    )
                )
            )
        }

        val boulders = listOf(
            floatArrayOf(10.5f, 0f), floatArrayOf(-12.5f, -4f), floatArrayOf(6.5f, -6.5f), floatArrayOf(-6.5f, -8.5f)
        )
        boulders.forEach { p ->
            val body = physics.addSphere(SphereBody(p[0], 1.6f, p[1], BOULDER_RADIUS, 70f)).also {
                it.buoyancy = .4f
                it.restitution = .25f
                it.rollFriction = .6f
            }
            props.add(
                Prop(
                    body,
                    listOf(ModelInstance(rockBody), ModelInstance(rockBumpLight), ModelInstance(rockBumpDark), ModelInstance(rockBumpLight), ModelInstance(rockBumpDark)),
                    listOf(
                        floatArrayOf(0f, 0f, 0f, 1f),
                        floatArrayOf(.78f, .52f, .18f, .42f),
                        floatArrayOf(-.7f, .3f, .62f, .4f),
                        floatArrayOf(.12f, -.82f, .5f, .38f),
                        floatArrayOf(-.28f, .22f, -.9f, .36f)
                    )
                )
            )
        }
        sync()
    }

    /** Copies physics transforms (position + rolling rotation) into the render instances. */
    fun sync() {
        for (i in 0 until props.size) {
            val prop = props[i]
            val b = prop.body
            position.set(b.x, b.y, b.z)
            rotation.set(b.qx, b.qy, b.qz, b.qw)
            base.set(position, rotation)
            for (j in 0 until prop.parts.size) {
                val o = prop.offsets[j]
                val scale = if (j == 0) b.radius else o[3] * b.radius
                prop.parts[j].transform.set(base).translate(o[0] * b.radius, o[1] * b.radius, o[2] * b.radius).scale(scale, scale, scale)
            }
        }
    }

    fun render(batch: ModelBatch, env: Environment, nearX: Float, nearZ: Float) {
        for (i in 0 until props.size) {
            val prop = props[i]
            val dx = prop.body.x - nearX
            val dz = prop.body.z - nearZ
            if (dx * dx + dz * dz > RENDER_DISTANCE * RENDER_DISTANCE) continue
            for (j in 0 until prop.parts.size) batch.render(prop.parts[j], env)
        }
    }

    fun dispose() {
        models.forEach { it.dispose() }
        models.clear()
        props.clear()
        populated = false
    }

    private fun sphere(color: Color): Model =
        builder.createSphere(2f, 2f, 2f, 16, 16, Material(ColorAttribute.createDiffuse(color)), usage).also { models.add(it) }

    private fun box(w: Float, h: Float, d: Float, color: Color): Model =
        builder.createBox(w, h, d, Material(ColorAttribute.createDiffuse(color)), usage).also { models.add(it) }

    private companion object {
        const val PUMPKIN_RADIUS = .36f
        const val BOULDER_RADIUS = .8f
        const val RENDER_DISTANCE = 70f
    }
}
