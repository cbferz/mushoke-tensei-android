# Engine notes

The Android entry point uses a GLSurfaceView with an ES 3 context. The frame callback requests a bounded number of draws, the renderer advances a 60 Hz simulation and the overlay draws the interface with Android Canvas. Activity events, overlay inputs and simulation share a lock. A separate AudioTrack worker synthesizes wind, plucked tones and interaction cues.

- Valley owns geography, stable site indices and colliders. Positive Y is up. One unit is one metre. North is negative Z.
- Game advances fixed steps with a 150 ms catch-up cap. Simulation is paused outside PLAY. Weather and the world clock have independent timers. Spellcasting and wards share mana. Dodges and weapon styles use stamina.
- Aim owns charge and manual elevation. Controls routes one contact through press, drag and release. Cancellation, pause and slot changes never fire. Preview rays and shots use shared contact tests. Render projects the hit through the shoulder camera. Game.spend updates the permanent mana reserve for both spells and wards.
- Grimoire defines 12 schools of seven spells each. Stable row-major spell IDs are referenced by saves, Battle and Effects. Battle owns short-lived projectiles, fields, damage, buffs, companion effects and elemental pairs. Guild appends teachers after fixed map generation to preserve site IDs. A companion and familiar can be active together.
- Book uses Hud coordinates for touch and display. The four quick slots, school practice, lesson flags, companion, sword style, fusion count and teleport anchor persist in v3. Temporary effects and cooldowns reset on load.
- Progress reads v2 into a new preferences file on first start. It keeps equipment counters, level floor, experience, health, gold and mana. The old terrain coordinates and mission flags do not apply to this region. Preserve the deterministic site order and seed when changing a v3 map, or migrate the consumed-site bitset.
- Scenery builds 16 m tiles once per GL context, with near and distant tree geometry. Architecture contains modular buildings. Actors batches villagers, the windmill rotor, creatures, pickups and spell effects. Mesh writes a 28-byte world vertex. Render uses a 1024-square directional depth texture on high detail. The sky uses a full screen triangle. The display surface is bounded to 1600 by 900.
- Hero reads the pinned GLB from assets. Each leg has independent hip, knee and ankle pivots. A two-link solver controls stance, toe pitch and swing height. Its skin is condensed to a 15-matrix palette using the source bind-space pivots. Changing that GLB requires rechecking stream offsets, joint groups, atlas and pivots. Gradle checks its SHA-256 before packaging.
- Controls tracks stick, sprint, orbit and pinch by pointer ID. Book shares the current pointer state for held casts and releases it on menus and cancellation. CanvasHud maps primitives to Android.
- Tests exercise traversal, collision, economy, combat, migration, touch and mesh construction. They do not measure performance on physical devices.

## Version 1.4

- Blade owns the guard, elemental edge, focus and sword gesture. Duel advances the telegraphed attack for area 9. Journey handles travel and retains the valley enemy array. Sanctum builds the arena and articulated knights.
- The optional schema 4 fields tournament, trophies, blade and focus default to zero on a 1.3 import. Temporary guard, stance and elemental buffs are cleared on travel.
- Render binds the hero atlas, shadow map, two texture arrays (paired colour and normal layers at 512 and 256), sky panorama and two scene attachments to units 0–6. On high detail the world pass writes emissive intensity to alpha, then finish.frag uses depth and colour for contact shadows, glow and contrast. Low detail renders directly.

## Version 1.9

- Reign handles areas 10–18, territory ownership and the academy. CrownScene builds the world mesh and Crowns provides the touch interface. Arts handles equipment, gesture recognition and the off-hand cooldown.
- Vault generates reciprocal edges using a seeded depth-first traversal. A breadth-first search locates the farthest chamber. Collision, geometry and the plan use one wall array.
- Chronicle extends schema 4 with optional c.* fields. Load ownership and seed before spawning, then restore gate, character positions, armour and party formation before validating player coordinates. The Android importer uses the default field set plus up to eight expedition health values. A portal and active combat buffs expire on travel.
- CampaignChecks runs through scripts/check.sh and the Gradle JUnit suite. It validates 200 layouts, equipment, exams, territory capture, travel, save compatibility and touch actions.
