# Aether Valley — Open World Design

## Product direction

Aether Valley is a single-player, third-person 3D open-world RPG for Android, built with Kotlin and libGDX.

- Rudeus is the only player-controlled character.
- All other named characters, villagers, merchants, animals, and monsters are simulated world entities.
- There is no main story campaign, mandatory quest chain, quest journal, or quest-gated progression.
- The core loop is free exploration, discovery, social interaction, magic practice, combat, crafting, trade, and inhabiting the world.
- The world should remain coherent when the player is elsewhere; distant simulation is deliberately cheaper than nearby simulation.

## Design rules

1. No quest gates: locations, collectibles, NPC dialogue, and progression must not require accepting or completing missions.
2. Exploration rewards are optional discoveries, not objectives. Crystals, flowers, runestones, and chests can be found and collected freely.
3. Character progression comes from exploration, practice, crafting, and combat experience.
4. Every interactive UI element must perform a real action. No decorative buttons pretending to work.
5. Prefer one dense, playable region over many empty regions.
6. Use only models, textures, audio, and animations whose licenses permit the intended distribution. Keep attribution with the assets.
7. Mobile performance is a first-class requirement: asset budgets, LOD, culling, bounded physics, and distance-based AI are required.

## Runtime architecture

- Core: game lifecycle, screen management, resource ownership, save/load.
- World: region streaming, terrain, environment, day/night, weather, interactables.
- Characters: Rudeus controller, NPC definitions, behavior state machines, relationships, dialogue, animation.
- Gameplay: magic projectiles, damage, combat, inventory, crafting, economy, transportation.
- Creatures: wildlife, monsters, hostile AI, companions.
- Android: touch input, graphics profiles, audio focus, lifecycle and device testing.

## World simulation tiers

- Near: full movement, animation, collision, perception, and interaction.
- Mid-range: simplified movement, schedules, needs, and encounters at reduced frequency.
- Distant: deterministic state updates without rendering or per-frame physics.
- Unloaded: persist only relevant state and resume from saved data when the region returns.

## Development milestones

1. Audit and stabilize the existing Android project.
2. Remove quest progression and keep free exploration interactions.
3. Finish Rudeus' model, rig, animation, and mobile controller.
4. Build one dense vertical-slice region with town, forest, cave, interiors, and points of interest.
5. Add licensed character models and NPC-specific animation/behavior.
6. Implement unified magic, combat, damage, and environmental interaction.
7. Add inventory, economy, crafting, and optional home activities.
8. Add time, weather, wildlife, and background world simulation.
9. Add persistent region/NPC/object state and robust save migration.
10. Optimize, test on physical Android devices, and publish reproducible APK builds.

## Current implementation notes

The existing codebase already contains a basic third-person world, touch controls, a data-driven NPC roster, basic combat, collectible exploration objects, and local preferences-based saves. These are foundations, not proof that the full design is complete. Generated NPC rigs are placeholders until individually licensed/created GLB models are integrated. The player GLB is also not currently bundled.

Quest stage fields and quest HUD/input have been removed from the active world screen and save model. Collectibles remain optional discoveries. Experience is now awarded by exploration pickups and combat defeats, with level thresholds independent of quests.

## Release gates

A build is not considered playable merely because Gradle succeeds. Release candidates must install and launch, load the world, render the player/NPCs, accept touch input, survive a sustained session, and preserve state across a restart. Emulator infrastructure failures must be distinguished from application failures; physical-device testing remains necessary.
