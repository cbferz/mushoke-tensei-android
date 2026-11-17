# Architecture baseline

## Rendering and runtime

- Native Android entry point: `MainActivity`.
- Game framework: libGDX Android backend.
- Language: Kotlin.
- Rendering: libGDX 3D ModelBatch pipeline.
- Initial camera: perspective camera positioned behind and above the player placeholder.
- Target simulation rate: 60 updates per second; gameplay systems will use a fixed-step accumulator.
- Orientation: sensor landscape.
- Runtime gameplay does not require network access.

## Planned modules

- `graphics`: camera, model loading, animation, lighting and materials.
- `world`: biome data, terrain, chunk streaming and environment.
- `player`: third-person movement and character state.
- `magic`: elemental spell definitions, mana and visual effects.
- `npc` and `quests`: dialogue, interaction and quest progression.
- `ui`: touch controls, HUD, inventory and menus.
- `save`: local profile and world persistence.

## Performance constraints

- Keep rendering and simulation on the libGDX render thread.
- Load and decode assets asynchronously; upload GPU resources on the render thread.
- Reuse model instances and temporary vectors where practical.
- Avoid per-frame allocations in hot update/render paths.
- Stream nearby world chunks and release distant resources.
- Profile on a physical Android device before increasing view distance or shadow quality.

## Content policy for assets

Only include assets whose individual licenses are confirmed as MIT, Apache-2.0, CC0 or OFL. Keep attribution and license records in `LICENSES.md` when required.
