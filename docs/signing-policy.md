# FN LAUNCHER release signing policy

FN LAUNCHER 1.0.0 is the first release under the new application ID `file.fnlaunchr.top`. The previous package IDs are separate Android apps and are not the release identity for this product.

## Release APKs

Every public release must be signed with the current private release key stored only in GitHub Actions repository secrets. The release workflow writes the decoded PKCS12 into the runner's temporary directory, lets Gradle sign the release variant with that key, and verifies that every published APK has exactly one signer.

The release workflow must fail closed if either the key or its password is unavailable. It must never fall back to an unsigned APK, the public Android debug key, or any key file committed to the source repository.

## Retired signing material

An older release process used a retired signing key that was exposed in repository history. That key is considered compromised and must never be used for FN LAUNCHER releases. The current branch no longer contains the retired PKCS12 file, but deleting a file in a new commit does not erase it from existing Git history; this document does not claim otherwise.

FN LAUNCHER 1.0.0 has a new Android application ID, so it is a clean installation rather than an in-place update to the old package. There is no reason to reuse the previously exposed signer for this package.

## Required GitHub Actions secrets

- `AERIX_KEYSTORE_P12`: base64-encoded PKCS12 for the current private signing key.
- `AERIX_KEYSTORE_PASSWORD`: the keystore and key password.
- `AERIX_KEYSTORE_ALIAS`: optional key alias; the existing release key defaults to `aerix`.

These secret names are retained to reuse the configured private release key. They are internal CI variable names, not the app's public brand. Never put keystore files or passwords in source code, commits, screenshots or chat messages.

## Debug builds

Debug builds use the Android debug keystore and the separate application ID `file.fnlaunchr.top.debug`. They are for testing only. The release build uses `file.fnlaunchr.top` and the private release signing key.
