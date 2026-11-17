# Build and release

## Requirements
- JDK 17
- Android SDK Platform 35 and Android Build Tools installed
- Gradle 8.11.1

## Local debug APK
From the repository root:

```bash
gradle --no-daemon assembleDebug
```

Output:
`app/build/outputs/apk/debug/app-debug.apk`

The debug package ID is `com.cbferz.mushokutensei.debug`.

## GitHub Actions debug artifact
Every push to `main`, pull request targeting `main`, or manual workflow dispatch runs **Android APK / Build debug APK**. Open the run, wait until it succeeds, then download the `mushoke-tensei-debug` artifact from the Artifacts section.

## Signed release APK
The release workflow runs for tags matching `v*`. Create a signing keystore locally and configure these repository Actions secrets:

- `KEYSTORE_BASE64`: base64-encoded keystore file contents
- `KEYSTORE_PASSWORD`: keystore password
- `KEY_ALIAS`: signing key alias
- `KEY_PASSWORD`: signing key password

Example encoding command (run locally; do not commit the keystore):

```bash
base64 -w 0 release.keystore
```

Create and push a version tag:

```bash
git tag v0.1.0
git push origin v0.1.0
```

The release job validates all four secrets, decodes the keystore into the ignored path `app/release.keystore`, builds `assembleRelease`, uploads the APK artifact and publishes a GitHub Release.

## Security notes
- Never commit `release.keystore`, passwords, signing keys or encoded keystore data.
- The debug APK is for testing and is not a Play Store release.
- Keep signing material private and maintain a secure backup.
