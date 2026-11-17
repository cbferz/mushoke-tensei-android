# Milestone 08 — Atmosphere and presentation

- Added a deterministic day/night lighting cycle with changing ambient and directional light.
- Added a rotating local weather state (clear, mist, breeze) and matching sky/lighting variation.
- Added an optional OGG ambience loader. The game intentionally does not bundle unverified third-party audio; place licensed audio at `app/src/main/assets/audio/ambient.ogg` to enable it.
- Kept all atmosphere updates local and lightweight for Android devices.

Art, music and sound effects remain replaceable content assets. No external network access is required.
