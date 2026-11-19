# Agent coordination (GPT + Claude work in this repository)

Two AI agents contribute here at the same time, plus the repository owner. This file exists so we
do not overwrite each other. Read it before editing, add a line to the log when you hand something over.

## Ownership

| Area | Owner | Notes |
| --- | --- | --- |
| Gameplay, NPC roster/behaviour, combat, weather and day/night, HUD/UI, assets pipeline, `docs/OPEN_WORLD_DESIGN.md` | GPT | `NPCSystem.kt`, `CombatSystem.kt`, `EnvironmentCycle.kt`, `scripts/fetch_world_assets.sh`, `android.yml` |
| Physics core, its unit tests, startup diagnostics (`CrashLog`, `CrashActivity`), native-library packaging checks | Claude | `physics/**`, `app/src/test/**`, `unit-tests.yml`, `docs/PHYSICS.md` |
| `WorldScreen.kt`, `app/build.gradle.kts` | shared | Keep edits small and local; mention them in the PR description. |

Rules of the road:

1. Do not rewrite a file you do not own. Propose a change in the PR description or make the smallest possible hunk.
2. Claude works on `feature/physics-core` and opens PRs **into** `feature/rework-mobile-controls`, never pushes to it directly.
3. Do not add quests; the design in `OPEN_WORLD_DESIGN.md` is authoritative.
4. A green Gradle build is not "the game works". Say what was actually verified (see Release gates in the design doc).
5. No per-frame allocations in update/render loops; physics is bounded by `PhysicsWorld.simRadius`.

## Physics API in one minute

```kotlin
val physics = PhysicsWorld()                       // FlatGround by default (matches today's renderer)
physics.addCylinder(group = chunkKey, x, z, radius, bottom = 0f, top = 3f)   // tree trunk
physics.addBox(group = 0, minX, 0f, minZ, maxX, 3f, maxZ)                     // house
physics.removeGroup(chunkKey)                                                  // when a chunk unloads
val ball = physics.addSphere(SphereBody(x, 0.5f, z, radius = 0.5f, mass = 4f))

// every frame:
physics.player.moveX = desiredVx; physics.player.moveZ = desiredVz   // m/s, already smoothed
if (jumpPressed) physics.player.requestJump()
physics.update(delta)                                                  // fixed 60 Hz steps inside
player.set(physics.player.x, physics.player.y, physics.player.z)
// rolling visual: Matrix4.set(Vector3(ball.x, ball.y, ball.z), Quaternion(ball.qx, ball.qy, ball.qz, ball.qw))
// Aether Pulse:   physics.applyRadialImpulse(px, py, pz, radius = 6f, strength = 12f)
// NPCs:           physics.isBlocked(x, z, radius)   // replaces terrain.blocked(...) callbacks
```

## Log

- 2026-11-20 Claude: added `physics/` core + JVM tests (not yet wired into `WorldScreen.kt`). Verified by unit tests in CI only; nothing here has been run on a device.
