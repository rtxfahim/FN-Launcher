# FN Launcher Website

The official FN Launcher landing page for Fahim Nodes. It uses a separate `fn-launcher-site` branch inside `rtxfahim/FN-Launcher`, so the launcher application source branch is not changed.

## Website

- Custom domain: https://launcher.fahimnodes.top
- Website branch: `fn-launcher-site`
- APK and release information: `rtxfahim/FN-Launcher` GitHub Releases

The page reads the latest public release from the GitHub Releases API and displays its version, release notes and attached APK download links automatically.

## One-time GitHub Pages setup

1. Open this repository's **Settings → Pages**.
2. Under **Build and deployment**, set **Source** to **GitHub Actions**.
3. The workflow in `.github/workflows/deploy.yml` deploys whenever the `fn-launcher-site` branch changes.
4. The `CNAME` file sets `launcher.fahimnodes.top`. Confirm this custom domain in Pages settings if GitHub asks.

## DNS

At the DNS provider for `fahimnodes.top`, add:

- Type: `CNAME`
- Name / Host: `launcher`
- Target: `rtxfahim.github.io`

After DNS resolves and GitHub verifies the domain, enable **Enforce HTTPS** in Pages settings.

## Publish a new APK

1. Open `rtxfahim/FN-Launcher` → **Releases** → **Draft a new release**.
2. Add a version tag such as `v1.0.2`.
3. Attach the signed APK and write the release notes.
4. Publish the release.

The website updates its release information automatically; no website file edits are required for routine APK releases.

Android app updates must be signed with the same trusted signing key as the installed app. Use Android's normal installation confirmation flow.
