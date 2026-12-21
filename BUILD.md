# Android build

Use JDK 17, Gradle 8.11.1, Android SDK 35 and the Android build tools. Open the root with Android Studio or run the following command at the project root.

```sh
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

The test APK is `app/build/outputs/apk/debug/app-debug.apk` with package `com.cbferz.mushokutensei.debug`. It targets Android 7.0 or later with OpenGL ES 3.0. No asset fetch step, NDK or network permission is needed by the game. Gradle resolves its build dependencies and JUnit during an uncached build.

Run `bash scripts/check.sh` with a JDK for the Android-independent tests. The twenty-one JUnit tests call the same checks.

## CI

The Android APK workflow builds the rewrite branch, main and pull requests into main. It runs tests, checks packaged resources byte for byte, verifies the APK signature and uploads `mushoke-tensei-debug` for 14 days. The workflow also builds a parallel test install with `gradle --no-daemon -Pstandalone :app:assembleDebug` after uploading the first artifact. The second artifact, `aether-steel-parallel`, has package `com.cbferz.mushokutensei.steel.tempo` and independent progress. Both build commands use the same local output path. The optional emulator job runs only when selected in a manual workflow dispatch. Review menu and gameplay screenshots separately from compilation results.

## Signing

A debug package uses the runner's debug key. A build from another machine can have a different signature. Preserve app data before switching signers. Release builds use a separate package without the debug suffix. For a signed release, supply the existing signing environment variables and an untracked `app/release.keystore`. The tag workflow uses the repository's four signing secrets and publishes a release only for version tags. Never commit signing material.

## Full offline 2.0 build

Run `gradle --no-daemon -Pstandalone :app:assembleDebug` to generate 42 stereo PCM tracks and 24 animated 256 px masks with the JDK in use. Allow at least 6 GB of free space for intermediates. Each track streams from an uncompressed asset descriptor. The GPU receives six RGBA8 array layers via 2 MiB strips. A build without the property uses 64 px masks and a small synthesized soundtrack. Both variants include the same models, game rules and controls.

The pre-baked models are checked in. To rebuild them with Blender, fetch the two upstream sources named in the character credits file and run the command in `scripts/bake_cast.py` from the repository root.

### Low-bandwidth transfer for the full debug build

The normal Android download is still the APK in `aether-steel-parallel`. For development machines with limited transfer size, the optional `aether-score-transfer` artifact omits the reproducible WAV data. Extract `valley.avpack` and use the exact source revision of the run with JDK 17 and Python 3.9 or later.

```sh
java scripts/Score.java build/media
python3 scripts/transfer.py valley.avpack valley.apk --score build/media/score
```

The transfer script restores the WAV bytes in place and checks the SHA-256 of the entire result before saving. Compare the digest with the full APK digest in the build log. The CI job also verifies all 48 full-resolution strips, 42 audio tracks, the 1 GiB minimum and a byte-for-byte round trip.
