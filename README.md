# FN LAUNCHER

<p align="center">
  <img src="App-logo-3.jpg" alt="FN LAUNCHER logo" width="180" />
</p>

<p align="center">
  <strong>FN LAUNCHER — Minecraft: Java Edition on Android</strong><br />
  A branded Android launcher maintained by the FahimNodes team.
</p>

<p align="center">
  <a href="https://github.com/rtxfahim/FN-Launcher/actions"><img src="https://img.shields.io/badge/Build-GitHub%20Actions-181717?style=for-the-badge&logo=github" alt="GitHub Actions"></a>
  <a href="https://github.com/rtxfahim/FN-Launcher/releases"><img src="https://img.shields.io/badge/Downloads-Releases-orange?style=for-the-badge&logo=android" alt="Releases"></a>
  <a href="https://dc.gg/Fahimnodes"><img src="https://img.shields.io/badge/Discord-FahimNodes-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Discord"></a>
  <a href="https://hub.fahimnodes.top"><img src="https://img.shields.io/badge/Website-FahimNodes-orange?style=for-the-badge&logo=googlechrome&logoColor=white" alt="FahimNodes Hub"></a>
</p>

## Project

FN LAUNCHER brings Minecraft: Java Edition profile management, accounts, versions, mod loaders, game files, themes and launcher tools together in an Android app. It is based on open-source launcher projects; the interface and FahimNodes branding have been customized for FN LAUNCHER.

**Current release target:** `1.0.2`  
**Release application ID:** `file.fnlaunchr.top`  
**Debug application ID:** `file.fnlaunchr.top.debug`

## Highlights

- Minecraft Java profiles and version selection.
- Microsoft, Ely.by and offline account options supported by the upstream launcher core.
- Vanilla and modded instances, including supported mod loaders.
- Instance management for mods, resource packs, shader packs, worlds and files.
- Bundled FN LAUNCHER startup video.
- Home screen with interactive 3D skin preview and profile selection.
- Theme and wallpaper controls.
- Local music playback and FahimNodes/Discord integration.
- FN LAUNCHER and Fast Client Discord Rich Presence routing.

## Download

Public release APKs are published in [GitHub Releases](https://github.com/rtxfahim/FN-Launcher/releases). Choose the universal full-runtime APK unless you specifically need an ABI split or no-runtime edition.

Do not install an APK from the Actions debug artifacts as the public release. Debug and release use different application IDs.

## Android package and user data

FN LAUNCHER 1.0.2 installs as `file.fnlaunchr.top`; the debug build installs as `file.fnlaunchr.top.debug`. Android uses the application ID for app-private storage.

This is a new package identity. Earlier installations under `net.al.aerixlauncher` or `net.kdt.pojavlaunch` remain separate apps. Android does not automatically move private app data, accounts, preferences or runtimes. Use the launcher's supported import action for accessible game files and instances, and sign in again. Read [the migration guide](docs/APP_ID_MIGRATION.md) before removing an older install.

## Team

**RTX FAHIM** — Developer / Owner  
Website: [me.fahimnodes.top](https://me.fahimnodes.top)

**DERX SIFAT** — Idea / Co-owner  
Website: [sifat.fahimnodes.top](https://sifat.fahimnodes.top)

FahimNodes: [hub.fahimnodes.top](https://hub.fahimnodes.top) · [Discord](https://dc.gg/Fahimnodes)

## Build

The Android project uses Gradle and JDK 21. Builds and release checks are run through [GitHub Actions](https://github.com/rtxfahim/FN-Launcher/actions). See [Build and Release](docs/BUILD_AND_RELEASE.md).

## Open-source licenses and attribution

FN LAUNCHER is a **remake and customized fork based on [Aerix Launcher](https://github.com/entitybrian69-bit/Aerix-launcher)**. This project was not written from scratch. The FahimNodes team has continued development on top of Aerix Launcher's existing source code, adding our own FN LAUNCHER branding, interface changes, features and integrations.

We openly acknowledge the original Aerix Launcher project and its authors/contributors. We do not claim ownership of their original work. FN-specific changes are our additions; the underlying source code and third-party components remain subject to their respective authors' copyrights and license terms.

The project also contains or builds on components from PojavLauncher/MojoLauncher and Zalith Launcher 2, along with other open-source projects. We aim to preserve the original project names, required copyright notices, license files and attributions. If you notice a missing credit or have a question about attribution or licensing, please contact us through [GitHub Issues](https://github.com/rtxfahim/FN-Launcher/issues); we are open to reviewing and correcting it.

The top-level [LICENSE](LICENSE) file is the **GNU Lesser General Public License v3.0 (LGPL-3.0)**. Individual upstream components may have their own license terms, which must also be followed. Please review the relevant license and notice files for the component you use.
