# Mushoku Tensei: Another World

Native Android 3D fantasy RPG prototype built with Kotlin and libGDX. Landscape orientation, third-person camera, local procedural exploration and offline-first gameplay.

## Current version: 0.3.0

Atmospheric lighting now follows a moving sun, with dynamic fog and a wider sprint camera.
This is an early-access 3D RPG prototype; its character rendering is still procedural on Android.

## Implemented

- Third-person camera with drag orbit and pinch zoom.
- Procedural local terrain chunks with deterministic placement and distance-based unloading.
- Touch joystick, keyboard movement, sprint and jump.
- Basic obstacle collision.
- Protective Aether Ward ability with mana regeneration and cooldown.
- Guide NPC, three collectible Aether Seeds and a short starter quest.
- Local save data for position, mana, collected items and quest state.
- Day/night lighting cycle and rotating local weather states.
- Optional OGG ambience loader; no audio is bundled by default.

## Build

See [BUILD.md](BUILD.md) for local build instructions, APK paths and GitHub Actions setup.

## Controls

See [docs/CONTROLS.md](docs/CONTROLS.md).

## License and third-party notices

See [LICENSE](LICENSE) and [LICENSES.md](LICENSES.md). The repository contains original placeholder geometry and code; no commercial game assets, soundtrack or character models are bundled.
