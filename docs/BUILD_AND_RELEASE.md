# FN LAUNCHER — Build and release

## Current public release target

- Product: **FN LAUNCHER**
- Version: **1.0.6**
- Release package: `file.fnlaunchr.top`
- Debug package: `file.fnlaunchr.top.debug`
- Full-runtime universal APK: `FN-LAUNCHER-1.0.6.apk`
- No-runtime universal APK: `FN-LAUNCHER-1.0.6-noruntime.apk`

The Android application ID controls the installed package and app-private data directory. For the release build that directory is `/data/user/0/file.fnlaunchr.top`. The source namespace `net.kdt.pojavlaunch` remains internal and does not change the data path.

## Testing and public release

Android source changes are checked with the repository's GitHub Actions workflows. The debug/testing build uses `file.fnlaunchr.top.debug` and is not the public release APK. The separate Nightly testing APK is `FN-LAUNCHER-Nightly.apk` and uses the same debug package identity. Its Gradle task is `:app_pojavlauncher:assembleNoruntimeNightly` (the `noruntimeNightly` variant).

The public release workflow builds both full-runtime and no-runtime release variants, splits the APKs by ABI, checks their package name and version, verifies one signer, generates SHA-256 checksums and publishes the assets to GitHub Releases. The in-app updater reads the latest stable release from this repository and selects an asset whose filename matches the device ABI and runtime edition.

## Signing

Release signing uses the current private key stored in GitHub Actions secrets. The key is decoded only into the runner's temporary directory. A missing key or password stops the release. The retired publicly exposed signer is not used. See [the signing policy](signing-policy.md).

## Required repository secrets

- `FN_LAUNCHER_KEYSTORE_P12` — Base64-encoded contents of the PKCS12 keystore.
- `FN_LAUNCHER_KEYSTORE_PASSWORD` — the keystore password.
- `FN_LAUNCHER_KEYSTORE_ALIAS` — key alias (defaults to `fnlauncher` if omitted).

Do not commit a keystore or share its password or Base64 contents.

## Data migration

Because `file.fnlaunchr.top` is a new application ID, the release installs as a separate app from previous package IDs. Follow [the package and data migration guide](APP_ID_MIGRATION.md) and keep the previous installation until your worlds and instances have been checked.
