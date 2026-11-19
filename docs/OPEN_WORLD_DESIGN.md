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

## Visual quality bar — required before another APK is presented

The previous build is a functional prototype, not an acceptable visual release. Do not label another build as a finished game while the following gaps remain.

### Art direction

- Target: polished anime-inspired fantasy RPG, with a cohesive painterly/stylized material language rather than primitive colored geometry.
- Use a consistent palette: natural greens and warm stone/wood in daylight; cool blue-violet shadows and controlled warm practical lights at night.
- Establish readable silhouettes, deliberate composition, atmospheric depth, and a clear focal point in every playable area.
- Character art must use rigged, animated, individually recognizable licensed/created models. Procedural mannequin rigs are development placeholders only.

### Environment and rendering

- Replace flat/generated placeholder ground and box-like structures with authored modular environment pieces, terrain materials, paths, cliffs, foliage, architecture, props, and interior kits.
- Use PBR-compatible material maps where supported (base color, normal, roughness/metallic), correct texture color spaces, mipmaps, anisotropic filtering, and sensible texture atlases.
- Add a coherent sky, distance fog, sun/ambient balance, contact shadows or a mobile-safe shadow approximation, emissive spell/lantern materials, and day/night color grading.
- Add vegetation variation, ground clutter, rocks, flowers, fences, signs, doors, windows, and believable village dressing. Avoid obvious repeated placements.
- Add LOD and distance culling; set device graphics profiles so higher detail does not make the game unusable on mid-range Android devices.

### Characters, animation, and effects

- Rudeus must have a proper rigged player model with idle, walk, run, jump, land, cast, hit, and interaction animations.
- Named NPCs must not all look like recolored copies. Use distinct licensed models, clothing silhouettes, hair, proportions, and animation sets.
- Spell effects need layered particles, trails, impact bursts, lighting/emissive response, and readable telegraphs; effects must be pooled and capped for mobile.
- Add responsive movement animation blending and foot placement; avoid static sliding characters.

### Interface and UX

- Replace debug-style HUD text and primitive rectangles with a designed fantasy UI: typography hierarchy, framed panels, icons, subtle texture, consistent spacing, legible contrast, and safe-area-aware scaling.
- Main menu, HUD, inventory, map, dialogue, settings, save/load, and interaction prompts must share one visual system.
- Touch targets must remain large and reachable in landscape mode. UI must scale across phone aspect ratios and support graphics/performance settings.
- Every visible control must be functional; remove any placeholder button or misleading indicator.

### Performance and validation

- Target stable 30 FPS on baseline supported Android hardware; offer a 60 FPS mode where thermals and GPU allow it.
- Profile frame time, draw calls, texture memory, shader cost, and loading stalls on physical devices.
- Avoid per-frame allocations in render/update loops. Pool particles and transient effects; stream or stage large asset loads.
- A visual candidate is not accepted from source inspection alone. Capture comparable in-game screenshots at daylight, night, village, forest, combat, menu, and inventory; inspect them for missing assets, flat lighting, clipping, unreadable UI, and placeholder geometry.
- No new APK should be described as a visual upgrade until these screenshots show a material improvement and the build/install/startup smoke tests pass.

### Current asset-pipeline status

The CI workflow downloads CC0 Quaternius and Kenney nature libraries before building and verifies that the resulting APK contains the world asset set. This provides environmental source assets, but it does not by itself make the rendered world high quality: runtime placement, materials, lighting, terrain, architecture, character models, animation, and UI still need substantial work. The current repository tree does not contain bundled character GLBs; Rudeus and named anime character models remain a separate licensed-asset task.

