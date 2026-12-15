#!/usr/bin/env python3
"""Guard the in-game account switch and live shader/resource-pack downloader."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"


def read(relative: str) -> str:
    path = JAVA / relative
    if not path.is_file():
        raise AssertionError(f"missing source file: {relative}")
    return path.read_text(encoding="utf-8")


menu = read("aerix/ui/game/GameMenuScreen.kt")
overlay = read("aerix/ui/game/GameMenuOverlayView.kt")
activity = read("game/GameActivity.java")
launcher = read("LauncherActivity.java")
downloads = read("aerix/ui/game/GameDownloadsScreen.kt")
bridge = read("aerix/bridge/PojavGameDownloadsBridge.kt")
strings = (ROOT / "app_pojavlauncher/src/main/res/values/aerix_strings.xml").read_text()

problems = []


def check(condition: bool, message: str) -> None:
    if not condition:
        problems.append(message)


# Account dropdown -> picker -> confirmed switch -> launcher selects account -> game relaunch.
check(".clickable(role = Role.Button) { showPicker = true }" in menu,
      "the in-game player name must open the account picker")
check("AccountPickerDialog(" in menu and "onPick = { picked ->" in menu,
      "the in-game account picker must expose saved accounts")
check("callbacks.onSwitchAccount(picked)" in menu,
      "choosing another account must reach the game activity")
check("private void switchAccount(AerixAccount account)" in activity and
      "Tools.restartLauncherActivityAndLaunch(this, account.getKey())" in activity,
      "the game activity must request a restart using the chosen account key")
check("override fun onSwitchAccount(account: AerixAccount)" in activity,
      "the floating menu must be wired to the account-switch handler")
check("private void relaunchGameIfRequested()" in launcher and
      "Accounts.setCurrent(candidate)" in launcher,
      "the launcher process must select the new account before relaunching the game")
check("R.string.aerix_ingame_menu_switch_account" in menu,
      "the in-game name control must show a Switch Account hint")

# FN floating menu -> live downloader -> resourcepacks/shaderpacks for the running instance.
check("onOpenDownloads = { page = GameMenuPage.DOWNLOADS }" in menu,
      "the main game menu must open the downloads page")
check("GameMenuPage.DOWNLOADS ->" in menu and "GameDownloadsScreen(" in menu,
      "the downloads page must be rendered inside the game")
check("AssetType.RESOURCE_PACK" in downloads and "AssetType.SHADER_PACK" in downloads,
      "the in-game downloader must offer resource packs and shaders")
check("AssetPlatform.entries.map { it.displayName }" in downloads,
      "the player must be able to choose Modrinth or CurseForge")
check("PojavGameDownloadsBridge.install(context, type, project, target)" in downloads,
      "the selected project must download into the running game profile")
check("PojavAssetBridge.install(type, file, activateInOptions = false)" in bridge,
      "the downloaded file must be copied into the target instance folder")
check("aerix_ingame_menu_downloads" in strings and "Shaders &amp; Resource Packs" in strings,
      "the floating FN menu entry must clearly advertise the download feature")
check("aerix_ingame_download_title" in strings and
      'name="aerix_ingame_download_title">Shaders &amp; Resource Packs' in strings,
      "the in-game downloader page title must identify shaders and resource packs")

if problems:
    print("in-game feature smoke: FAILED")
    for problem in problems:
        print("  -", problem)
    sys.exit(1)

print("in-game feature smoke: account switch and live shader/resource-pack download are wired")
