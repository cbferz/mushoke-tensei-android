# Aether Valley 0.3.1 — Crash compatibility fix

## Fixes
- Release APK is no longer minified or obfuscated. This avoids reflection failures caused by renamed or removed no-argument constructors.
- Application classes and constructors are explicitly retained for libGDX and GLTF reflection.
- Crash report build marker now correctly identifies 0.3.1.

## Version
- versionCode: 4
- versionName: 0.3.1

This is an early-access Android test build. It still requires device verification on the affected Huawei HBN-LX9 / Maleoon 910.
