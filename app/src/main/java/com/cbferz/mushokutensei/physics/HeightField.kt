package com.cbferz.mushokutensei.physics

import kotlin.math.sqrt

/**
 * Ground the physics world stands on. Pure math: no libGDX, no OpenGL, so it can be unit-tested
 * on the JVM. The game currently renders a flat ground; the interface exists so rolling hills,
 * ponds and slopes work in physics before the renderer needs them.
 */
interface HeightField {
    fun heightAt(x: Float, z: Float): Float

    /** Water surface height at (x, z), or [NO_WATER] when the spot is dry. */
    fun waterLevelAt(x: Float, z: Float): Float = NO_WATER

    /** Writes the unit surface normal into out[0..2]. Allocation-free. */
    fun normalAt(x: Float, z: Float, out: FloatArray) {
        val e = 0.25f
        val gx = (heightAt(x + e, z) - heightAt(x - e, z)) / (2f * e)
        val gz = (heightAt(x, z + e) - heightAt(x, z - e)) / (2f * e)
        val inv = 1f / sqrt(gx * gx + 1f + gz * gz)
        out[0] = -gx * inv
        out[1] = inv
        out[2] = -gz * inv
    }

    companion object {
        const val NO_WATER = -1.0e9f
    }
}

/** Perfectly flat, dry ground at y = 0 (what the renderer draws today). */
object FlatGround : HeightField {
    override fun heightAt(x: Float, z: Float): Float = 0f
    override fun normalAt(x: Float, z: Float, out: FloatArray) {
        out[0] = 0f
        out[1] = 1f
        out[2] = 0f
    }
}
