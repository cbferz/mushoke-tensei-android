# Mushoku Tensei: Another World

Native Android 3D fantasy RPG prototype built with Kotlin and libGDX. The game uses a third-person camera, landscape orientation, and local-first gameplay.

## Requirements

- JDK 17
- Android SDK (API 35)
- Gradle 8.11.1 or compatible wrapper

## Build debug APK

```bash
gradle --no-daemon assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions

Push to `main` to build a debug APK. Download it from the workflow run's **Artifacts** section. Push a `v*` tag to create a signed release; configure `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in repository Actions secrets first.

## Current scope

The project now includes a third-person 3D exploration prototype, procedural local chunks, orbit camera controls, pinch zoom, and a start menu. Character locomotion, interactions, progression, and save systems are implemented in subsequent milestones.
