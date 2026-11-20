# Physics core

Owner: Claude (see `ai.talk` for the coordination protocol). Code: `app/src/main/java/com/cbferz/mushokutensei/physics/`,
tests: `app/src/test/java/com/cbferz/mushokutensei/physics/PhysicsWorldTest.kt`, CI: `.github/workflows/unit-tests.yml`.

Pure Kotlin, no libGDX types, so it runs in plain JVM unit tests. Bounded and allocation-free per frame.

## What it simulates

- Fixed 60 Hz step, at most 4 steps per rendered frame (no spiral of death), frame-rate independent.
- Capsule character: gravity 14 m/s², jump 5.35 m/s (~1 m apex, same feel as before), coyote time 0.12 s,
  jump buffer 0.16 s, step-up 0.55 m, slope limit 48°, sliding along walls, swimming/buoyancy in water.
- Dynamic spheres (pumpkins, boulders): restitution, rolling friction, rolling rotation as a quaternion,
  sleeping, buoyancy, sphere-sphere collisions, pushed by the character with a force cap so a boulder cannot be
  shoved at walking speed.
- Static cylinder/box colliders in a uniform grid; add/remove by group id (one group per terrain chunk).
- Aether Pulse: radial impulse on spheres.
- Spheres further than `simRadius` (48 m) from the player are frozen. NaN/infinite state is repaired and counted
  in `nonFiniteResets`.

## API

```kotlin
val physics = PhysicsWorld()                                   // FlatGround by default (matches today's renderer)
physics.addCylinder(group, x, z, radius, bottom = 0f, top = 3f) // tree trunk, rock
physics.addBox(group, minX, 0f, minZ, maxX, 3f, maxZ)           // house
physics.removeGroup(group)                                      // when a chunk unloads
val ball = physics.addSphere(SphereBody(x, 0.5f, z, radius = 0.5f, mass = 4f))

// every frame
physics.player.moveX = desiredVx; physics.player.moveZ = desiredVz   // m/s, already smoothed
if (jumpPressed) physics.player.requestJump()
physics.update(delta)
player.set(physics.player.x, physics.player.y, physics.player.z)
physics.applyRadialImpulse(px, py, pz, radius = 7f, strength = 14f)    // Aether Pulse
physics.isBlocked(x, z, radius)                                        // NPC walkability
```

Terrain height/water come from the `HeightField` interface; the current world is flat, so `FlatGround` is used.

## Wiring in the game

- `WorldScreen.move()` feeds the smoothed input into `physics.player` and copies the result back.
- `Terrain` registers one cylinder per tree/rock blocker, grouped per chunk, and the three village footprints
  in a permanent group.
- `PhysicsProps.kt` owns the visible pushable pumpkins and boulders.

## Not done yet / known gaps

- Nature GLB assets and NPCs are not registered as colliders (NPCs still use `Terrain.blocked`).
- No real terrain height: everything runs on `FlatGround`.
- Verified by JVM unit tests only. Not verified on a device or emulator.
