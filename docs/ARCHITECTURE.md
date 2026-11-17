# Architecture

## Runtime
- Android entry point: `MainActivity`.
- Kotlin + libGDX Android backend, 3D `ModelBatch` renderer.
- Landscape orientation; target simulation cadence 60 Hz.
- Local-only world generation and persistence; runtime does not require INTERNET permission.

## Systems
- `WorldScreen`: player movement, camera, touch HUD and scene composition.
- `ChunkWorld`: deterministic terrain chunks, obstacle collision and interaction lookup.
- `EnvironmentCycle`: local day/night lighting and weather presentation.
- `AudioManager`: optional licensed OGG ambience.
- `LocalSave`: versioned local Preferences save data.
- `GameConfig`: centralized tuning constants.

## Performance
- Reuse shared model assets for repeated environment objects.
- Keep rendering and scene mutation on the libGDX render thread.
- Bound active terrain chunks by the view radius.
- Avoid network dependencies and unnecessary per-frame allocations.
- Profile on physical Android hardware before increasing chunk density or view distance.

## Content policy for this repository
Only add assets with verified redistribution rights. Keep source, author, license, and attribution in `LICENSES.md`.
