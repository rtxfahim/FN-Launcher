# FN Launcher Website

Official FN Launcher landing page for Fahim Nodes.

- Custom domain: https://launcher.fahimnodes.top
- Website branch: `fn-launcher-site`
- Published files: `site/` only
- Launcher source repository: `rtxfahim/FN-Launcher`
- APK downloads and release notes: public GitHub Releases

## Design and assets

The site follows the supplied reference video: sticky navigation, large hero, real app preview, orange stats band, feature ticker, latest release notes, features, screenshot gallery, team section, download panel, FAQ and dark footer. FN brand assets and app screenshots are stored in `site/assets/`; FN badges cover old sidebar marks visible in a few source screenshots.

The GitHub Pages workflow publishes only the `site/` folder, not the app source tree.

## Automatic release information

The page reads the latest public GitHub Release. When a new release is published with an APK attached, the website updates its version, release notes and download links automatically. Android updates must be signed with the same trusted signing key as the installed app and follow Android's normal installation confirmation.

## GitHub Pages and DNS

The workflow in `.github/workflows/deploy.yml` deploys this branch with GitHub Actions and enables Pages when needed. `site/CNAME` contains `launcher.fahimnodes.top`.

DNS record:
- Type: `CNAME`
- Host: `launcher`
- Target: `rtxfahim.github.io`

After DNS resolves and GitHub verifies the custom domain, enable HTTPS in Pages settings if GitHub has not already enabled it.
