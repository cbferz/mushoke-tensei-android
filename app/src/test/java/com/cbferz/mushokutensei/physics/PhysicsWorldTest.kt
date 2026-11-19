package com.cbferz.mushokutensei.physics

import java.util.Random
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FRAME = 1f / 60f

private fun PhysicsWorld.run(seconds: Float, each: (Int) -> Unit = {}) {
    val frames = (seconds * 60f).toInt()
    for (i in 0 until frames) {
        each(i)
        update(FRAME)
    }
}

/** The player stands at the origin by default; tests about loose spheres must not drop them onto the player. */
private fun PhysicsWorld.parkPlayer() = player.teleport(-30f, 0f, -30f)

private class SlopeX(private val k: Float) : HeightField {
    override fun heightAt(x: Float, z: Float): Float = k * x
}

private class Pond(private val ground: Float, private val water: Float) : HeightField {
    override fun heightAt(x: Float, z: Float): Float = ground
    override fun waterLevelAt(x: Float, z: Float): Float = water
}

class PhysicsWorldTest {

    // ------------------------------------------------------------ character

    @Test
    fun characterFallsAndLandsOnFlatGround() {
        val world = PhysicsWorld()
        world.player.teleport(0f, 5f, 0f)
        world.run(2f)
        assertTrue("should be grounded", world.player.grounded)
        assertEquals(0f, world.player.y, 1e-3f)
    }

    @Test
    fun jumpApexMatchesPhysics() {
        val world = PhysicsWorld()
        world.player.teleport(0f, 0f, 0f)
        world.run(0.5f)
        var peak = 0f
        world.player.requestJump()
        world.run(1.5f) { peak = maxOf(peak, world.player.y) }
        val expected = world.player.jumpSpeed * world.player.jumpSpeed / (2f * PhysicsWorld.GRAVITY)
        assertEquals(expected, peak, 0.12f)
        assertTrue("lands again", world.player.grounded)
    }

    @Test
    fun cannotWalkThroughTallCylinderAndIsNotStuckOnIt() {
        val world = PhysicsWorld()
        world.addCylinder(1, 3f, 0f, 1f, 0f, 4f)
        world.player.moveX = 4f
        world.run(3f)
        assertTrue("x=${world.player.x}", world.player.x <= 3f - 1f - world.player.radius + 0.03f)
    }

    @Test
    fun slidesAlongWallInsteadOfStopping() {
        val world = PhysicsWorld()
        world.addBox(1, 2f, 0f, -10f, 3f, 3f, 10f)
        world.player.moveX = 2.8f
        world.player.moveZ = 2.8f
        world.run(2f)
        assertTrue("x=${world.player.x}", world.player.x <= 2f - world.player.radius + 0.03f)
        assertTrue("z=${world.player.z}", world.player.z > 3f)
    }

    @Test
    fun stepsUpOntoLowLedgeButNotTallOne() {
        val low = PhysicsWorld()
        low.addBox(1, 1f, 0f, -2f, 4f, 0.3f, 2f)
        low.player.moveX = 3f
        low.run(0.8f)
        assertTrue("x=${low.player.x}", low.player.x > 1.5f)
        assertEquals(0.3f, low.player.y, 1e-3f)
        assertTrue(low.player.grounded)

        val tall = PhysicsWorld()
        tall.addBox(1, 1f, 0f, -2f, 4f, 1.2f, 2f)
        tall.player.moveX = 3f
        tall.run(2f)
        assertTrue("x=${tall.player.x}", tall.player.x <= 1f - tall.player.radius + 0.03f)
        assertEquals(0f, tall.player.y, 1e-3f)
    }

    @Test
    fun gentleSlopeIsWalkableAndStaysGrounded() {
        val world = PhysicsWorld(SlopeX(0.3f))
        world.player.teleport(0f, 0f, 0f)
        world.player.moveX = 3f
        world.run(2f)
        assertTrue("x=${world.player.x}", world.player.x > 5f)
        assertEquals(0.3f * world.player.x, world.player.y, 0.05f)
        assertTrue(world.player.grounded)
    }

    @Test
    fun steepSlopeCannotBeClimbedAndCharacterSlidesBack() {
        val world = PhysicsWorld(SlopeX(2f))
        world.player.teleport(0f, 0f, 0f)
        world.player.moveX = 3f
        world.run(2f)
        assertTrue("x=${world.player.x}", world.player.x < 0.3f)
        assertTrue(world.player.onSteepSlope)
    }

    @Test
    fun characterInsideColliderIsPushedOut() {
        val world = PhysicsWorld()
        world.addCylinder(1, 0f, 0f, 1f, 0f, 3f)
        world.player.teleport(0.2f, 0f, 0.1f)
        world.run(0.2f)
        val d = sqrt(world.player.x * world.player.x + world.player.z * world.player.z)
        assertTrue("d=$d", d >= 1f + world.player.radius - 0.02f)
    }

    @Test
    fun characterFloatsWhenSwimming() {
        val world = PhysicsWorld(Pond(ground = -1f, water = 1f))
        world.player.teleport(0f, -1f, 0f)
        world.run(4f)
        assertTrue(world.player.inWater)
        assertTrue("y=${world.player.y}", world.player.y > -0.45f && world.player.y < 0.25f)
    }

    @Test
    fun simulationIsFrameRateIndependent() {
        val fast = PhysicsWorld()
        fast.player.moveX = 3f
        fast.run(1f)

        val slow = PhysicsWorld()
        slow.player.moveX = 3f
        for (i in 0 until 30) slow.update(1f / 30f)

        assertEquals(fast.player.x, slow.player.x, 0.06f)
    }

    // ------------------------------------------------------------ spheres

    @Test
    fun sphereSettlesOnGroundAndSleeps() {
        val world = PhysicsWorld()
        world.parkPlayer()
        val ball = world.addSphere(SphereBody(0f, 5f, 0f, 0.5f))
        world.run(5f)
        assertEquals(0.5f, ball.y, 0.02f)
        assertTrue(ball.sleeping)
    }

    @Test
    fun sphereBouncesWithDecayingHeight() {
        val world = PhysicsWorld()
        world.parkPlayer()
        val ball = world.addSphere(SphereBody(0f, 4f, 0f, 0.5f))
        var impacts = 0
        var previousVy = ball.vy
        var peak1 = 0f
        var peak2 = 0f
        world.run(4f) {
            if (previousVy < 0f && ball.vy > 0f) impacts++
            when (impacts) {
                1 -> peak1 = maxOf(peak1, ball.y)
                2 -> peak2 = maxOf(peak2, ball.y)
            }
            previousVy = ball.vy
        }
        assertTrue("peak1=$peak1", peak1 > 0.8f && peak1 < 4f)
        assertTrue("peak2=$peak2 peak1=$peak1", peak2 < peak1)
    }

    @Test
    fun sphereRollsDownhillAndRotates() {
        val world = PhysicsWorld(SlopeX(-0.4f))
        world.parkPlayer()
        val ball = world.addSphere(SphereBody(0f, 0.6f, 0f, 0.5f))
        world.run(3f)
        assertTrue("x=${ball.x}", ball.x > 2f)
        assertTrue("rotated", abs(ball.qw - 1f) > 0.01f)
        val len = sqrt(ball.qx * ball.qx + ball.qy * ball.qy + ball.qz * ball.qz + ball.qw * ball.qw)
        assertEquals(1f, len, 1e-3f)
    }

    @Test
    fun sphereStopsAtCylinderWall() {
        val world = PhysicsWorld()
        world.parkPlayer()
        world.addCylinder(1, 4f, 0f, 1f, 0f, 3f)
        val ball = world.addSphere(SphereBody(0f, 0.5f, 0f, 0.5f))
        ball.vx = 6f
        var maxX = 0f
        world.run(3f) { maxX = maxOf(maxX, ball.x) }
        assertTrue("maxX=$maxX", maxX <= 4f - 1f - 0.5f + 0.05f)
    }

    @Test
    fun sphereFloatsInWater() {
        val world = PhysicsWorld(Pond(ground = -2f, water = 1f))
        world.parkPlayer()
        val ball = world.addSphere(SphereBody(0f, -1f, 0f, 0.5f, 1f))
        world.run(5f)
        assertTrue("y=${ball.y}", ball.y > 0.4f && ball.y < 1.2f)
    }

    @Test
    fun spheresCollideAndConserveRoughMomentum() {
        val world = PhysicsWorld()
        world.parkPlayer()
        val a = world.addSphere(SphereBody(0f, 0.5f, 0f, 0.5f, 4f))
        val b = world.addSphere(SphereBody(3f, 0.5f, 0f, 0.5f, 4f))
        a.vx = 5f
        world.run(1.5f)
        assertTrue("b should have been pushed: vx=${b.vx} x=${b.x}", b.x > 3.5f)
        assertTrue("no overlap", sqrt((b.x - a.x) * (b.x - a.x)) >= 0.95f)
    }

    @Test
    fun radialImpulseWakesAndPushesSpheres() {
        val world = PhysicsWorld()
        world.parkPlayer()
        val ball = world.addSphere(SphereBody(1f, 0.5f, 0f, 0.5f))
        world.run(1.5f)
        assertTrue("should be asleep first", ball.sleeping)
        world.applyRadialImpulse(0f, 0.5f, 0f, 5f, 10f)
        assertFalse(ball.sleeping)
        assertTrue("vx=${ball.vx}", ball.vx > 0.5f)
    }

    @Test
    fun farAwaySpheresAreFrozen() {
        val world = PhysicsWorld()
        world.simRadius = 20f
        val far = world.addSphere(SphereBody(100f, 5f, 0f, 0.5f))
        world.run(1f)
        assertEquals(5f, far.y, 1e-6f)
    }

    // ------------------------------------------------------------ character vs sphere

    @Test
    fun characterPushesLightSphere() {
        val world = PhysicsWorld()
        val ball = world.addSphere(SphereBody(1.3f, 0.5f, 0f, 0.5f, 2f))
        world.player.moveX = 3f
        world.run(2f)
        assertTrue("ball.x=${ball.x}", ball.x > 4f)
        assertTrue("ball is ahead", ball.x - world.player.x >= world.player.radius + 0.5f - 0.1f)
    }

    @Test
    fun characterBarelyMovesHeavyBoulderAndDoesNotOverlapIt() {
        val world = PhysicsWorld()
        val boulder = world.addSphere(SphereBody(2f, 1f, 0f, 1f, 400f))
        world.player.moveX = 3f
        world.run(2f)
        assertTrue("moved ${boulder.x - 2f}", boulder.x - 2f < 1.8f)
        val gap = boulder.x - world.player.x
        assertTrue("gap=$gap", gap >= world.player.radius + 1f - 0.08f)
    }

    // ------------------------------------------------------------ statics bookkeeping

    @Test
    fun removingGroupRemovesItsColliders() {
        val world = PhysicsWorld()
        world.addCylinder(7, 5f, 0f, 1f, 0f, 3f)
        world.addCylinder(8, -5f, 0f, 1f, 0f, 3f)
        assertTrue(world.isBlocked(4.6f, 0f, 0.42f))
        world.removeGroup(7)
        assertFalse(world.isBlocked(4.6f, 0f, 0.42f))
        assertTrue(world.isBlocked(-4.6f, 0f, 0.42f))
        assertEquals(1, world.staticCount)
    }

    @Test
    fun lowObstaclesDoNotBlockWalkersInQueries() {
        val world = PhysicsWorld()
        world.addBox(1, 0f, 0f, 0f, 1f, 0.2f, 1f)
        assertFalse(world.isBlocked(0.5f, 0.5f, 0.42f))
    }

    // ------------------------------------------------------------ robustness

    private fun chaosRun(seed: Long): FloatArray {
        val world = PhysicsWorld()
        val rng = Random(seed)
        for (i in 0 until 40) {
            world.addCylinder(1, rng.nextFloat() * 60f - 30f, rng.nextFloat() * 60f - 30f, 0.5f + rng.nextFloat(), 0f, 4f)
        }
        for (i in 0 until 10) {
            val x = rng.nextFloat() * 50f - 25f
            val z = rng.nextFloat() * 50f - 25f
            world.addBox(2, x, 0f, z, x + 2f + rng.nextFloat() * 3f, 1f + rng.nextFloat() * 2f, z + 2f + rng.nextFloat() * 3f)
        }
        for (i in 0 until 20) {
            val s = world.addSphere(SphereBody(rng.nextFloat() * 20f - 10f, 1f + rng.nextFloat() * 4f, rng.nextFloat() * 20f - 10f, 0.3f + rng.nextFloat() * 0.7f, 1f + rng.nextFloat() * 30f))
            s.vx = rng.nextFloat() * 10f - 5f
            s.vz = rng.nextFloat() * 10f - 5f
        }
        val input = Random(seed + 1)
        world.run(20f) { frame ->
            if (frame % 30 == 0) {
                world.player.moveX = input.nextFloat() * 6f - 3f
                world.player.moveZ = input.nextFloat() * 6f - 3f
            }
            if (frame % 97 == 0) world.player.requestJump()
            if (frame % 240 == 0) world.applyRadialImpulse(world.player.x, 0.5f, world.player.z, 6f, 12f)
        }
        assertEquals("non-finite repairs", 0, world.nonFiniteResets)
        val out = FloatArray(3 + world.spheres.size * 3)
        out[0] = world.player.x; out[1] = world.player.y; out[2] = world.player.z
        world.spheres.forEachIndexed { i, s ->
            assertTrue("sphere $i finite", s.x.isFinite() && s.y.isFinite() && s.z.isFinite())
            assertTrue("sphere $i above ground y=${s.y}", s.y >= s.radius - 0.1f)
            out[3 + i * 3] = s.x; out[4 + i * 3] = s.y; out[5 + i * 3] = s.z
        }
        assertTrue("player finite", world.player.x.isFinite() && world.player.y.isFinite() && world.player.z.isFinite())
        assertTrue("player above ground y=${world.player.y}", world.player.y >= -0.01f)
        return out
    }

    @Test
    fun chaoticSessionStaysFiniteAndSane() {
        chaosRun(42L)
        chaosRun(7L)
    }

    @Test
    fun simulationIsDeterministic() {
        val first = chaosRun(1234L)
        val second = chaosRun(1234L)
        assertTrue("same inputs must give identical results", first.contentEquals(second))
    }
}
