package com.cbferz.mushokutensei.physics

import kotlin.math.cos

/**
 * The player-controlled body: a vertical capsule whose feet are at (x, y, z).
 *
 * The game sets [moveX]/[moveZ] (desired horizontal velocity, metres per second) every frame and
 * calls [requestJump]; [PhysicsWorld] owns gravity, ground contact, slopes, steps, collisions
 * and water, and writes the result back into x/y/z.
 */
class CharacterBody(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    var radius = 0.42f
    var height = 1.75f

    /** Desired horizontal velocity from input (already smoothed by the controller). */
    var moveX = 0f
    var moveZ = 0f

    /** Actual velocity after collisions; read it for animation and for pushing other bodies. */
    var vx = 0f
    var vy = 0f
    var vz = 0f

    var grounded = false
        internal set
    var inWater = false
        internal set

    /** 0..1: how much of the capsule is below the water surface. */
    var submerged = 0f
        internal set
    var onSteepSlope = false
        internal set

    var jumpSpeed = 5.35f
    var stepHeight = 0.55f

    /** Slopes steeper than this cannot be climbed; the character slides back down. */
    var maxSlopeDegrees = 48f
        set(value) {
            field = value
            cosMaxSlope = cos(Math.toRadians(value.toDouble())).toFloat()
        }
    internal var cosMaxSlope = cos(Math.toRadians(48.0)).toFloat()

    internal var coyoteTimer = 0f
    internal var jumpBuffer = 0f
    internal var safeX = x
    internal var safeY = y
    internal var safeZ = z

    /** Jump is buffered briefly so a slightly early tap still counts when landing. */
    fun requestJump() {
        jumpBuffer = JUMP_BUFFER_SECONDS
    }

    fun teleport(nx: Float, ny: Float, nz: Float) {
        x = nx; y = ny; z = nz
        vx = 0f; vy = 0f; vz = 0f
        safeX = nx; safeY = ny; safeZ = nz
        grounded = false
    }

    companion object {
        const val JUMP_BUFFER_SECONDS = 0.16f
        const val COYOTE_SECONDS = 0.12f
    }
}

/**
 * A dynamic ball (boulder, pumpkin, barrel standing in as a sphere). Rotation is tracked as a
 * quaternion (qx, qy, qz, qw) so the renderer can show it actually rolling.
 */
class SphereBody(var x: Float, var y: Float, var z: Float, val radius: Float, val mass: Float = 4f) {
    var vx = 0f
    var vy = 0f
    var vz = 0f

    var qx = 0f
    var qy = 0f
    var qz = 0f
    var qw = 1f

    /** Angular velocity (rad/s, world frame). */
    var wx = 0f
    var wy = 0f
    var wz = 0f

    var restitution = 0.45f
    var rollFriction = 0.35f

    /** > 1 floats (wood, pumpkin); < 1 sinks (stone). Fraction of gravity cancelled when fully submerged. */
    var buoyancy = 1.4f

    var sleeping = false
        internal set
    internal var sleepTimer = 0f

    internal val homeX = x
    internal val homeY = y
    internal val homeZ = z

    fun wake() {
        sleeping = false
        sleepTimer = 0f
    }

    fun speedSquared(): Float = vx * vx + vy * vy + vz * vz
}
