# Engine notes

The Android entry point uses a GLSurfaceView with an ES 3 context. The frame callback requests a bounded number of draws, the renderer advances a 60 Hz simulation and the overlay draws the interface with Android Canvas. Activity events, overlay inputs and simulation share a lock. A separate AudioTrack worker synthesizes wind, plucked tones and interaction cues.

- Valley owns geography, stable site indices and colliders. Positive Y is up. One unit is one metre. North is negative Z.
- Game advances fixed steps with a 150 ms catch-up cap. Simulation is paused outside PLAY. Weather and the world clock have independent timers. Attacks, defence and recovery share a single mana pool.
- Progress reads v2 into a new preferences file on first start. It keeps equipment counters, level floor, experience, health, gold and mana. The old terrain coordinates and mission flags do not apply to this region. Preserve the deterministic site order and seed when changing a v3 map, or migrate the consumed-site bitset.
- Scenery builds 16 m tiles once per GL context, with near and distant tree geometry. Architecture contains modular buildings. Actors batches villagers, the windmill rotor, creatures, pickups and spell effects. Mesh writes a 28-byte world vertex. Render uses a 1024-square directional depth texture on high detail. The sky uses a full screen triangle. The display surface is bounded to 1600 by 900.
- Hero reads the pinned GLB from assets. Its skin is condensed to a small matrix palette using the source bind-space pivots. Changing that GLB requires rechecking stream offsets, joint groups, atlas and pivots. Gradle checks its SHA-256 before packaging.
- Controls tracks stick, sprint, orbit and pinch by pointer ID. Hud uses the same logical coordinates for drawing and hit testing. CanvasHud maps primitives to Android.
- Tests exercise traversal, collision, economy, combat, migration, touch and mesh construction. They do not measure performance on physical devices.
