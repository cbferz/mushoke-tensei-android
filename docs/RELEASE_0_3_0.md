# Aether Valley 0.3.0 — Early Access

## Visual update
- Dynamic time-of-day lighting with a moving directional sun.
- Dawn/dusk color transitions and night-tinted ambient illumination.
- Atmospheric fog blended with the current sky and weather state.
- Longer camera view distance and a wider field of view while sprinting.

## Gameplay retained
- Offline third-person exploration, touch controls and local saves.
- Village, NPC interactions, hostile encounters and magic abilities.
- Collectibles, quest progression, inventory and merchant.

## Device compatibility
The Android player avatar remains a procedural mobile-safe 3D character. The bundled 136-joint GLB player model is intentionally not rendered on Android until its skin is converted to a mobile-safe rig. This avoids reintroducing the previously observed shader bone-palette crash.

## Release note
This is an early-access test build. If repository signing secrets are not configured, the release APK is signed with Gradle's default debug key. It is for direct testing and is not a Google Play production build.


Release pipeline: triggered from the feature branch after the workflow signing condition was corrected.
