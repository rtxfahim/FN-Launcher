# FN Launcher Website

Official FN Launcher landing page for Fahim Nodes.

- Custom domain: https://launcher.fahimnodes.top
- Website branch: `fn-launcher-site`
- Launcher source repository: `rtxfahim/FN-Launcher`
- APK downloads and release notes: public GitHub Releases

## Design

This site follows the supplied reference video: sticky navigation, large hero, real app preview, orange stats band, animated feature ticker, release notes, feature cards, screenshot gallery, team section, download panel, FAQ and dark footer.

Branded images and app screenshots are copied into this branch under `assets/`. The original launcher development branch is not changed. Existing old app sidebar marks inside screenshots are covered by an FN logo overlay.

## Automatic release information

The page reads the latest public GitHub Release. When a new release is published with an APK attached, the website updates its version, release notes and download links automatically. Android updates must be signed with the same trusted signing key as the installed app and follow Android's normal installation confirmation.

## GitHub Pages and DNS

The workflow in `.github/workflows/deploy.yml` deploys this branch with GitHub Actions and requests Pages enablement. The root `CNAME` file contains `launcher.fahimnodes.top`.

DNS record:
- Type: `CNAME`
- Host: `launcher`
- Target: `rtxfahim.github.io`

After DNS resolves and GitHub verifies the custom domain, enable HTTPS in Pages settings if GitHub has not already enabled it.
