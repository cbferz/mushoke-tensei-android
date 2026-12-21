# Android build

Use JDK 17, Gradle 8.11.1, Android SDK 35, the Android build tools and FFmpeg with libvorbis on PATH. Open the root with Android Studio or run the following command at the project root.

```sh
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

The test APK is `app/build/outputs/apk/debug/app-debug.apk` with package `com.cbferz.mushokutensei.gates.mobile`. It targets Android 7.0 or later with OpenGL ES 3.0. No asset fetch step, NDK or network permission is needed by the game. Gradle resolves its build dependencies and JUnit during an uncached build.

Run `bash scripts/check.sh` with a JDK for the Android-independent tests. The twenty-two JUnit tests call the same checks.

## CI

The Android APK workflow builds the rewrite branch, main and pull requests into main. It runs tests, checks packaged resources byte for byte, verifies the APK signature and uploads `aether-gates-mobile` for 14 days. The workflow also builds a parallel test install with `gradle --no-daemon -Pstandalone :app:assembleDebug` after uploading the first artifact. The second artifact, `aether-gates-hd`, has package `com.cbferz.mushokutensei.steel.gates` and independent progress. Both build commands use the same local output path. The optional emulator job runs on manual request or a push tagged `[device-check]` in the commit message. Review menu and gameplay screenshots separately from compilation results.

## Signing

A debug package uses the runner's debug key. A build from another machine can have a different signature. Preserve app data before switching signers. Release builds use a separate package without the debug suffix. For a signed release, supply the existing signing environment variables and an untracked `app/release.keystore`. The tag workflow uses the repository's four signing secrets and publishes a release only for version tags. Never commit signing material.

## Offline assets in 2.1

Run `gradle --no-daemon -Pstandalone :app:assembleDebug` for the HD version. Both builds encode the 42 generated tracks to stereo Vorbis at 32 kHz. Each intermediate WAV is deleted after encoding. The two builds reuse the same encoded score. Mobile uses 1024 px maps and 64 px spell frames. HD uses 4096 px maps and 128 px frames.

Each route has a unique four-channel survey. RG stores slopes, B stores diffuse shading, and A blends the trail with its surroundings. The map follows the same spline used for altars, obstacles and the escort. Only one map is allocated on the GPU. Each frame uploads two of its 32 strips. The HD renderer samples every second pixel on devices limited to 2048 px. The base surfaces are used during the initial upload.

### Restoring the HD transfer

For a smaller developer download, use the `aether-land-transfer` artifact from the exact same revision. Extract valley.avpack and run the following with JDK 17 and Python 3.9 or later.

```sh
mkdir -p build/relief
javac -d build/relief scripts/Relief.java app/src/main/java/com/cbferz/mushokutensei/Trail.java
java -cp build/relief com.cbferz.mushokutensei.Relief build/media 4096
python3 scripts/transfer.py valley.avpack valley.apk --routes build/media/routes
```

The script restores the map bytes and checks the SHA-256 digest of the complete signed APK. CI also checks every asset count and verifies a byte-for-byte round trip.
