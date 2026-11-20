package com.cbferz.mushokutensei.physics

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Small, bounded, allocation-free physics for a mobile open world (see docs/OPEN_WORLD_DESIGN.md).
 *
 *  - fixed 60 Hz timestep with a capped number of steps per frame (no spiral of death)
 *  - one capsule character: gravity, slopes, step-up, sliding along walls, swimming, coyote jump
 *  - dynamic spheres: bounce, roll, sleep, float, collide with ground/statics/each other/character
 *  - bodies farther than [simRadius] from the player are frozen (distance-based simulation)
 *
 * Pure Kotlin on purpose: no libGDX, no OpenGL. It is unit-tested on the JVM in CI.
 */
class PhysicsWorld(var field: HeightField = FlatGround) {
    val player = CharacterBody()
    val spheres = ArrayList<SphereBody>()

    /** Spheres beyond this distance from the player are not simulated. */
    var simRadius = 48f

    /** Optional hard limit of the playable disc around the origin. */
    var worldRadius = Float.MAX_VALUE

    /** How many times a non-finite value had to be repaired. Should stay 0; shown in diagnostics. */
    var nonFiniteResets = 0
        private set

    val staticCount: Int get() = statics.size

    private val statics = StaticIndex()
    private val near = ArrayList<StaticCollider>(32)
    private val nearGround = ArrayList<StaticCollider>(16)
    private val nearSphere = ArrayList<StaticCollider>(16)
    private val normal = FloatArray(3)
    private var accumulator = 0f

    fun addCylinder(group: Int, x: Float, z: Float, radius: Float, bottom: Float, top: Float) =
        statics.add(CylinderCollider(group, x, z, radius, bottom, top))

    fun addBox(group: Int, minX: Float, minY: Float, minZ: Float, maxX: Float, maxY: Float, maxZ: Float) =
        statics.add(BoxCollider(group, minX, minY, minZ, maxX, maxY, maxZ))

    fun removeGroup(group: Int) = statics.removeGroup(group)

    fun clearStatics() = statics.clear()

    fun addSphere(body: SphereBody): SphereBody {
        spheres.add(body)
        return body
    }

    /** True if a circle of [radius] at (x, z) overlaps a static collider that would block a walker at height [y]. */
    fun isBlocked(x: Float, z: Float, radius: Float, y: Float = 0f, height: Float = 1.75f, step: Float = 0.55f): Boolean {
        statics.gather(x - radius, x + radius, z - radius, z + radius, near)
        for (i in 0 until near.size) {
            val s = near[i]
            if (y + step >= s.top || y + height <= s.bottom) continue
            if (overlapsCircle(s, x, z, radius)) return true
        }
        return false
    }

    fun groundHeight(x: Float, z: Float): Float = field.heightAt(x, z)

    /** Advances the simulation by a real frame time; internally runs fixed steps. */
    fun update(frameSeconds: Float) {
        if (!(frameSeconds > 0f)) return
        accumulator += min(frameSeconds, MAX_FRAME_SECONDS)
        var steps = 0
        while (accumulator >= FIXED_DT && steps < MAX_STEPS_PER_FRAME) {
            step(FIXED_DT)
            accumulator -= FIXED_DT
            steps++
        }
        if (steps == MAX_STEPS_PER_FRAME) accumulator = 0f
    }

    /** Aether Pulse and similar: pushes every nearby sphere away from the centre. */
    fun applyRadialImpulse(cx: Float, cy: Float, cz: Float, radius: Float, strength: Float) {
        for (i in 0 until spheres.size) {
            val b = spheres[i]
            var dx = b.x - cx
            var dy = b.y - cy
            var dz = b.z - cz
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d >= radius) continue
            if (d < 1e-4f) { dx = 0f; dy = 1f; dz = 0f } else { dx /= d; dy /= d; dz /= d }
            dy += 0.35f // a little upward kick so things hop instead of grinding along the ground
            val falloff = 1f - d / radius
            val dv = strength * falloff / max(1f, b.mass * 0.25f)
            b.vx += dx * dv
            b.vy += dy * dv
            b.vz += dz * dv
            b.wake()
        }
    }

    // ---------------------------------------------------------------- stepping

    private fun step(dt: Float) {
        stepCharacter(dt)
        val p = player
        val simR2 = simRadius * simRadius
        for (i in 0 until spheres.size) {
            val b = spheres[i]
            val dx = b.x - p.x
            val dz = b.z - p.z
            if (dx * dx + dz * dz > simR2) continue
            stepSphere(b, dt)
        }
        for (i in 0 until spheres.size) {
            val a = spheres[i]
            for (j in i + 1 until spheres.size) collideSpheres(a, spheres[j])
        }
        for (i in 0 until spheres.size) collideCharacterSphere(p, spheres[i])
        sanitize()
    }

    // ---------------------------------------------------------------- character

    private fun stepCharacter(dt: Float) {
        val c = player
        c.jumpBuffer = max(0f, c.jumpBuffer - dt)
        c.coyoteTimer = if (c.grounded) CharacterBody.COYOTE_SECONDS else max(0f, c.coyoteTimer - dt)

        val water = field.waterLevelAt(c.x, c.z)
        c.submerged = if (water > HeightField.NO_WATER * 0.5f) ((water - c.y) / c.height).coerceIn(0f, 1f) else 0f
        c.inWater = c.submerged > 0.3f

        var wantX = c.moveX
        var wantZ = c.moveZ
        if (c.inWater) {
            val k = 1f - 0.45f * c.submerged
            wantX *= k
            wantZ *= k
        }

        field.normalAt(c.x, c.z, normal)
        c.onSteepSlope = c.grounded && normal[1] < c.cosMaxSlope
        if (c.onSteepSlope) {
            // Too steep to stand on: cancel the uphill part of the input and slide downhill.
            val hl = sqrt(normal[0] * normal[0] + normal[2] * normal[2])
            if (hl > 1e-4f) {
                val dx = normal[0] / hl
                val dz = normal[2] / hl
                val uphill = -(wantX * dx + wantZ * dz)
                if (uphill > 0f) {
                    wantX += dx * uphill
                    wantZ += dz * uphill
                }
                wantX += dx * SLIDE_SPEED
                wantZ += dz * SLIDE_SPEED
            }
        }

        c.vx = wantX
        c.vz = wantZ
        moveHorizontal(c, wantX * dt, wantZ * dt)

        // Vertical motion -----------------------------------------------------
        if (c.jumpBuffer > 0f) {
            if ((c.grounded || c.coyoteTimer > 0f) && !c.onSteepSlope) {
                c.vy = c.jumpSpeed
                c.grounded = false
                c.coyoteTimer = 0f
                c.jumpBuffer = 0f
            } else if (c.inWater) {
                c.vy = max(c.vy, SWIM_UP_SPEED)
                c.jumpBuffer = 0f
            }
        }

        c.vy -= GRAVITY * dt
        if (c.submerged > 0.3f) {
            c.vy += BUOYANCY_ACCEL * (c.submerged - 0.3f) * dt
            c.vy *= 1f - min(1f, 5f * c.submerged * dt)
        }
        c.vy = c.vy.coerceIn(-TERMINAL_SPEED, TERMINAL_SPEED)

        val ground = groundAt(c.x, c.z, c.y, c.radius, c.stepHeight)
        var ny = c.y + c.vy * dt
        if (c.vy <= 0f) {
            if (ny <= ground) {
                ny = ground
                c.vy = 0f
                c.grounded = true
            } else if (c.grounded && c.y - ground <= SNAP_DOWN) {
                // Walking down a slope or off a low ledge: stay glued to the ground.
                ny = ground
                c.vy = 0f
            } else {
                c.grounded = false
            }
        } else {
            c.grounded = false
        }
        c.y = ny
        if (c.y < ground - 2f) c.y = ground // safety net: never fall through the world
    }

    private fun moveHorizontal(c: CharacterBody, dx: Float, dz: Float) {
        if (dx != 0f || dz != 0f) {
            if (canWalkTo(c, c.x + dx, c.z + dz)) {
                c.x += dx
                c.z += dz
            } else {
                var moved = false
                if (dx != 0f && canWalkTo(c, c.x + dx, c.z)) { c.x += dx; moved = true }
                if (dz != 0f && canWalkTo(c, c.x, c.z + dz)) { c.z += dz; moved = true }
                if (!moved) { c.vx = 0f; c.vz = 0f }
            }
        }
        resolveCharacterPenetration(c)
        if (worldRadius < Float.MAX_VALUE) {
            val d = sqrt(c.x * c.x + c.z * c.z)
            if (d > worldRadius) {
                c.x *= worldRadius / d
                c.z *= worldRadius / d
            }
        }
    }

    /** Terrain too steep (while walking on it) blocks movement; ledges within step height do not. */
    private fun canWalkTo(c: CharacterBody, nx: Float, nz: Float): Boolean {
        if (!c.grounded) return true
        val dx = nx - c.x
        val dz = nz - c.z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist < 1e-6f) return true
        val rise = field.heightAt(nx, nz) - field.heightAt(c.x, c.z)
        val tanMax = sqrt(1f - c.cosMaxSlope * c.cosMaxSlope) / c.cosMaxSlope
        if (rise > dist * tanMax + 0.002f) return false
        val ledge = groundAt(nx, nz, c.y, c.radius, c.stepHeight)
        return ledge - c.y <= c.stepHeight
    }

    private fun groundAt(x: Float, z: Float, y: Float, radius: Float, stepHeight: Float): Float {
        var g = field.heightAt(x, z)
        val r = radius * 0.6f
        statics.gather(x - r, x + r, z - r, z + r, nearGround)
        for (i in 0 until nearGround.size) {
            val s = nearGround[i]
            if (s.top <= y + stepHeight && s.top > g && coversPoint(s, x, z, r)) g = s.top
        }
        return g
    }

    private fun coversPoint(s: StaticCollider, x: Float, z: Float, margin: Float): Boolean = when (s) {
        is CylinderCollider -> {
            val dx = x - s.cx
            val dz = z - s.cz
            val rr = s.radius + margin
            dx * dx + dz * dz <= rr * rr
        }
        is BoxCollider -> x >= s.minX - margin && x <= s.maxX + margin && z >= s.minZ - margin && z <= s.maxZ + margin
    }

    private fun overlapsCircle(s: StaticCollider, x: Float, z: Float, radius: Float): Boolean = when (s) {
        is CylinderCollider -> {
            val dx = x - s.cx
            val dz = z - s.cz
            val rr = radius + s.radius
            dx * dx + dz * dz < rr * rr
        }
        is BoxCollider -> {
            val px = x.coerceIn(s.minX, s.maxX)
            val pz = z.coerceIn(s.minZ, s.maxZ)
            val dx = x - px
            val dz = z - pz
            dx * dx + dz * dz < radius * radius
        }
    }

    private fun resolveCharacterPenetration(c: CharacterBody) {
        for (iteration in 0 until 3) {
            statics.gather(c.x - c.radius, c.x + c.radius, c.z - c.radius, c.z + c.radius, near)
            var pushed = false
            for (i in 0 until near.size) {
                val s = near[i]
                // Low obstacles are stepped onto; only taller ones are walls.
                if (c.y + c.stepHeight >= s.top || c.y + c.height <= s.bottom) continue
                if (pushCircleOut(s, c)) pushed = true
            }
            if (!pushed) return
        }
    }

    private fun pushCircleOut(s: StaticCollider, c: CharacterBody): Boolean {
        val r = c.radius
        return when (s) {
            is CylinderCollider -> {
                var dx = c.x - s.cx
                var dz = c.z - s.cz
                val sumR = r + s.radius
                val d2 = dx * dx + dz * dz
                if (d2 >= sumR * sumR) return false
                val d = sqrt(d2)
                if (d < 1e-5f) { dx = 1f; dz = 0f } else { dx /= d; dz /= d }
                val push = sumR - d
                c.x += dx * push
                c.z += dz * push
                true
            }
            is BoxCollider -> {
                val px = c.x.coerceIn(s.minX, s.maxX)
                val pz = c.z.coerceIn(s.minZ, s.maxZ)
                val dx = c.x - px
                val dz = c.z - pz
                val d2 = dx * dx + dz * dz
                if (d2 >= r * r && !(dx == 0f && dz == 0f)) return false
                if (dx == 0f && dz == 0f) {
                    // Centre is inside the box: leave through the nearest face.
                    val toMinX = c.x - s.minX
                    val toMaxX = s.maxX - c.x
                    val toMinZ = c.z - s.minZ
                    val toMaxZ = s.maxZ - c.z
                    val m = min(min(toMinX, toMaxX), min(toMinZ, toMaxZ))
                    when (m) {
                        toMinX -> c.x = s.minX - r
                        toMaxX -> c.x = s.maxX + r
                        toMinZ -> c.z = s.minZ - r
                        else -> c.z = s.maxZ + r
                    }
                    return true
                }
                val d = sqrt(d2)
                val push = r - d
                c.x += dx / d * push
                c.z += dz / d * push
                true
            }
        }
    }

    // ---------------------------------------------------------------- spheres

    private fun stepSphere(b: SphereBody, dt: Float) {
        if (b.sleeping) return

        b.vy -= GRAVITY * dt
        val water = field.waterLevelAt(b.x, b.z)
        if (water > HeightField.NO_WATER * 0.5f) {
            val fraction = ((water - (b.y - b.radius)) / (2f * b.radius)).coerceIn(0f, 1f)
            if (fraction > 0f) {
                b.vy += GRAVITY * b.buoyancy * fraction * dt
                val drag = max(0f, 1f - 3f * fraction * dt)
                b.vx *= drag
                b.vy *= drag
                b.vz *= drag
            }
        }
        val air = 1f - 0.08f * dt
        b.vx *= air
        b.vy *= air
        b.vz *= air

        val speed = sqrt(b.speedSquared())
        val substeps = ceil(speed * dt / (b.radius * 0.5f)).toInt().coerceIn(1, 4)
        val h = dt / substeps
        var contact = false
        for (k in 0 until substeps) {
            b.x += b.vx * h
            b.y += b.vy * h
            b.z += b.vz * h
            if (collideSphereGround(b, h)) contact = true
            collideSphereStatics(b)
            integrateRotation(b, h)
        }

        if (contact && b.speedSquared() < SLEEP_SPEED * SLEEP_SPEED) {
            b.sleepTimer += dt
            if (b.sleepTimer > SLEEP_SECONDS) {
                b.sleeping = true
                b.vx = 0f; b.vy = 0f; b.vz = 0f
                b.wx = 0f; b.wy = 0f; b.wz = 0f
            }
        } else {
            b.sleepTimer = 0f
        }
    }

    private fun collideSphereGround(b: SphereBody, h: Float): Boolean {
        val g = field.heightAt(b.x, b.z)
        val pen = g + b.radius - b.y
        if (pen <= 0f) return false
        field.normalAt(b.x, b.z, normal)
        val nx = normal[0]
        val ny = normal[1]
        val nz = normal[2]
        b.y += pen

        val vn = b.vx * nx + b.vy * ny + b.vz * nz
        if (vn < 0f) {
            val e = if (-vn > BOUNCE_MIN_SPEED) b.restitution else 0f
            val j = -(1f + e) * vn
            b.vx += nx * j
            b.vy += ny * j
            b.vz += nz * j
        }
        // Rolling resistance acts on the tangential part only.
        val vn2 = b.vx * nx + b.vy * ny + b.vz * nz
        val tx = b.vx - nx * vn2
        val ty = b.vy - ny * vn2
        val tz = b.vz - nz * vn2
        val keep = max(0f, 1f - b.rollFriction * h)
        b.vx = nx * vn2 + tx * keep
        b.vy = ny * vn2 + ty * keep
        b.vz = nz * vn2 + tz * keep

        // Rolling without slipping: omega = (n x v_t) / r.
        val vx = tx * keep
        val vy = ty * keep
        val vz = tz * keep
        b.wx = (ny * vz - nz * vy) / b.radius
        b.wy = (nz * vx - nx * vz) / b.radius
        b.wz = (nx * vy - ny * vx) / b.radius
        return true
    }

    private fun collideSphereStatics(b: SphereBody) {
        statics.gather(b.x - b.radius, b.x + b.radius, b.z - b.radius, b.z + b.radius, nearSphere)
        for (i in 0 until nearSphere.size) {
            val s = nearSphere[i]
            when (s) {
                is CylinderCollider -> {
                    if (b.y - b.radius >= s.top || b.y + b.radius <= s.bottom) continue
                    var dx = b.x - s.cx
                    var dz = b.z - s.cz
                    val sumR = b.radius + s.radius
                    val d2 = dx * dx + dz * dz
                    if (d2 >= sumR * sumR) continue
                    val d = sqrt(d2)
                    if (d < 1e-5f) { dx = 1f; dz = 0f } else { dx /= d; dz /= d }
                    bounceOff(b, dx, 0f, dz, sumR - d)
                }
                is BoxCollider -> {
                    val px = b.x.coerceIn(s.minX, s.maxX)
                    val py = b.y.coerceIn(s.bottom, s.top)
                    val pz = b.z.coerceIn(s.minZ, s.maxZ)
                    var dx = b.x - px
                    var dy = b.y - py
                    var dz = b.z - pz
                    val d2 = dx * dx + dy * dy + dz * dz
                    if (d2 >= b.radius * b.radius) continue
                    val d = sqrt(d2)
                    if (d < 1e-5f) { dx = 0f; dy = 1f; dz = 0f } else { dx /= d; dy /= d; dz /= d }
                    bounceOff(b, dx, dy, dz, b.radius - d)
                }
            }
        }
    }

    private fun bounceOff(b: SphereBody, nx: Float, ny: Float, nz: Float, penetration: Float) {
        b.x += nx * penetration
        b.y += ny * penetration
        b.z += nz * penetration
        val vn = b.vx * nx + b.vy * ny + b.vz * nz
        if (vn < 0f) {
            val e = if (-vn > BOUNCE_MIN_SPEED) b.restitution * 0.7f else 0f
            val j = -(1f + e) * vn
            b.vx += nx * j
            b.vy += ny * j
            b.vz += nz * j
        }
    }

    private fun integrateRotation(b: SphereBody, h: Float) {
        if (b.wx == 0f && b.wy == 0f && b.wz == 0f) return
        val half = 0.5f * h
        val nqx = b.qx + half * (b.qw * b.wx + b.wy * b.qz - b.wz * b.qy)
        val nqy = b.qy + half * (b.qw * b.wy + b.wz * b.qx - b.wx * b.qz)
        val nqz = b.qz + half * (b.qw * b.wz + b.wx * b.qy - b.wy * b.qx)
        val nqw = b.qw + half * (-(b.wx * b.qx + b.wy * b.qy + b.wz * b.qz))
        val len = sqrt(nqx * nqx + nqy * nqy + nqz * nqz + nqw * nqw)
        if (len < 1e-6f) return
        b.qx = nqx / len
        b.qy = nqy / len
        b.qz = nqz / len
        b.qw = nqw / len
    }

    private fun collideSpheres(a: SphereBody, b: SphereBody) {
        if (a.sleeping && b.sleeping) return
        val dx = b.x - a.x
        val dy = b.y - a.y
        val dz = b.z - a.z
        val sumR = a.radius + b.radius
        val d2 = dx * dx + dy * dy + dz * dz
        if (d2 >= sumR * sumR) return
        val d = sqrt(d2)
        val nx: Float
        val ny: Float
        val nz: Float
        if (d < 1e-5f) { nx = 1f; ny = 0f; nz = 0f } else { nx = dx / d; ny = dy / d; nz = dz / d }
        val pen = sumR - d
        val ia = 1f / a.mass
        val ib = 1f / b.mass
        val total = ia + ib
        a.x -= nx * pen * (ia / total); a.y -= ny * pen * (ia / total); a.z -= nz * pen * (ia / total)
        b.x += nx * pen * (ib / total); b.y += ny * pen * (ib / total); b.z += nz * pen * (ib / total)
        val rel = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny + (b.vz - a.vz) * nz
        if (rel < 0f) {
            val j = -(1f + SPHERE_RESTITUTION) * rel / total
            a.vx -= nx * j * ia; a.vy -= ny * j * ia; a.vz -= nz * j * ia
            b.vx += nx * j * ib; b.vy += ny * j * ib; b.vz += nz * j * ib
        }
        a.wake()
        b.wake()
    }

    /** Character is a capsule; it is much heavier than light props but yields to boulders. */
    private fun collideCharacterSphere(c: CharacterBody, b: SphereBody) {
        val rc = c.radius
        val low = c.y + rc
        val high = max(low, c.y + c.height - rc)
        val py = b.y.coerceIn(low, high)
        val dx = b.x - c.x
        val dy = b.y - py
        val dz = b.z - c.z
        val sumR = rc + b.radius
        val d2 = dx * dx + dy * dy + dz * dz
        if (d2 >= sumR * sumR) return
        val d = sqrt(d2)
        val nx: Float
        val ny: Float
        val nz: Float
        if (d < 1e-5f) { nx = 1f; ny = 0f; nz = 0f } else { nx = dx / d; ny = dy / d; nz = dz / d }
        val pen = sumR - d
        val mc = CHARACTER_MASS
        val ms = b.mass
        val sphereShare = mc / (mc + ms)
        b.x += nx * pen * sphereShare
        b.y += ny * pen * sphereShare
        b.z += nz * pen * sphereShare
        // The character gives way horizontally in proportion to how heavy the sphere is.
        val charShare = ms / (mc + ms)
        c.x -= nx * pen * charShare
        c.z -= nz * pen * charShare

        val rel = (b.vx - c.vx) * nx + (b.vy - c.vy) * ny + (b.vz - c.vz) * nz
        if (rel < 0f) {
            val total = 1f / mc + 1f / ms
            val j = -(1f + CHARACTER_RESTITUTION) * rel / total
            // Input sets the character's speed directly, so without a cap a person would accelerate
            // a boulder to walking speed. Limit the push to what a limited force can achieve.
            val dv = min(j / ms, CHARACTER_PUSH_FORCE / ms * FIXED_DT)
            b.vx += nx * dv
            b.vy += ny * dv
            b.vz += nz * dv
        }
        b.wake()
    }

    // ---------------------------------------------------------------- safety

    private fun sanitize() {
        val c = player
        if (c.x.isFinite() && c.y.isFinite() && c.z.isFinite() && c.vy.isFinite()) {
            c.safeX = c.x; c.safeY = c.y; c.safeZ = c.z
        } else {
            c.x = c.safeX; c.y = c.safeY; c.z = c.safeZ
            c.vx = 0f; c.vy = 0f; c.vz = 0f
            nonFiniteResets++
        }
        for (i in 0 until spheres.size) {
            val b = spheres[i]
            val ok = b.x.isFinite() && b.y.isFinite() && b.z.isFinite() &&
                b.vx.isFinite() && b.vy.isFinite() && b.vz.isFinite() &&
                b.qx.isFinite() && b.qy.isFinite() && b.qz.isFinite() && b.qw.isFinite()
            if (!ok) {
                b.x = b.homeX; b.y = b.homeY; b.z = b.homeZ
                b.vx = 0f; b.vy = 0f; b.vz = 0f
                b.wx = 0f; b.wy = 0f; b.wz = 0f
                b.qx = 0f; b.qy = 0f; b.qz = 0f; b.qw = 1f
                b.wake()
                nonFiniteResets++
            }
        }
    }

    companion object {
        const val FIXED_DT = 1f / 60f
        const val MAX_STEPS_PER_FRAME = 4
        const val MAX_FRAME_SECONDS = 0.1f

        /** Matches the hand-tuned jump feel the game already had (14 m/s^2, 5.35 m/s jump = ~1 m). */
        const val GRAVITY = 14f
        const val TERMINAL_SPEED = 30f
        const val SLIDE_SPEED = 3f
        const val SNAP_DOWN = 0.35f
        const val SWIM_UP_SPEED = 3.4f
        const val BUOYANCY_ACCEL = 60f

        const val SLEEP_SPEED = 0.08f
        const val SLEEP_SECONDS = 0.5f
        const val BOUNCE_MIN_SPEED = 1.2f
        const val SPHERE_RESTITUTION = 0.35f
        const val CHARACTER_MASS = 60f
        const val CHARACTER_RESTITUTION = 0.15f

        /** Newtons the character can apply when pushing a sphere (60 kg walker, 300 N). */
        const val CHARACTER_PUSH_FORCE = 300f
    }
}
