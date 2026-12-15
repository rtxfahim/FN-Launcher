#!/usr/bin/env python3
"""Smoke checks for the expanded, tap-the-control first-run guide."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/aerix"
GUIDE = SRC / "guide/AerixGuideSteps.kt"
OVERLAY = SRC / "guide/AerixGuide.kt"
DIALOGS = SRC / "guide/AerixGuideDialogs.kt"
SHELL = SRC / "ui/AerixLauncherScreen.kt"
HOME = SRC / "ui/screens/HomeScreen.kt"
NAV = SRC / "ui/AerixNavigationRail.kt"
SETTINGS = SRC / "ui/screens/SettingsScreen.kt"
UPDATER = SRC / "ui/screens/LauncherUpdateCheckButton.kt"
CREATE = SRC / "ui/screens/CreateInstanceScreen.kt"
WALLPAPERS = SRC / "ui/screens/WallpapersScreen.kt"
ACCOUNTS = SRC / "ui/screens/AccountsScreen.kt"

problems = []


def check(condition, message):
    if not condition:
        problems.append(message)


guide = GUIDE.read_text()
overlay = OVERLAY.read_text()
dialogs = DIALOGS.read_text()
shell = SHELL.read_text()
home = HOME.read_text()
nav = NAV.read_text()
settings = SETTINGS.read_text()
updater = UPDATER.read_text()
create = CREATE.read_text()
wallpapers = WALLPAPERS.read_text()
accounts = ACCOUNTS.read_text()

# Fourteen user-facing guide targets cover launcher setup, game memory, accounts and installation.
expected = (
    "HOME_SETTINGS", "WALLPAPERS_TAB", "WALLPAPER_PICK", "GAME_TAB",
    "RAM_ALLOCATION", "ABOUT_TAB", "UPDATES_CHECK", "ACCOUNTS_OPEN",
    "ACCOUNT_METHODS", "CREATE_INSTANCE", "MINECRAFT_VERSION", "LOADER",
    "INSTALL_VERSION", "HOME_RETURN",
)
for target in expected:
    check(f"const val {target}" in guide, f"missing tutorial target {target}")
check(guide.count("GuideStep(") == len(expected),
      f"the beginner guide must contain exactly {len(expected)} steps")

# A tap advances only the currently expected target. Installation waits for real success.
check("currentTarget != key" in guide, "unrelated taps must not advance the guide")
check("installPending = true" in guide and "fun installCompleted()" in guide,
      "the install step must wait for the profile installer callback")
check("stepIndex = targetOrder.indexOf(HOME_RETURN)" in guide,
      "the Home return step should be unlocked only after installation completes")
check("AerixPreferences.saveGuidePlayed(true)" in guide,
      "start/skip must persist the user's first-run choice")

# The overlay must be transparent to input rather than acting like a full-screen Next button.
check(".clickable(" not in overlay, "the overlay must not capture all launcher taps")
check("Tap anywhere to continue" not in overlay,
      "the guide must instruct the player to tap the highlighted control")
check("Tap the highlighted control" in overlay,
      "the overlay should explicitly ask for the highlighted action")

# Start/Skip offer and completion message are separate, explicit UI states.
check('"Start Tutorial"' in dialogs and '"Skip Tutorial"' in dialogs,
      "first-run dialog must have Start Tutorial and Skip Tutorial actions")
check('"Tutorial Completed!"' in dialogs and 'ready to use' in dialogs,
      "completion dialog must confirm the launcher is ready")
check("AerixPreferences.guideV107ChoiceSaved" in shell and "notificationPromptAnswered" in shell,
      "show the tutorial offer only once, after the notification prompt")
check("FirstRunTutorialOfferDialog(" in shell and "AerixGuideState.skip()" in shell,
      "the shell must wire Start and Skip to the persisted guide state")
check("if (AerixGuideState.running)" in shell,
      "the spotlight must remain active across launcher sections")

# Every guide target is attached to a real interactive control.
check("guideKey = AerixGuideState.HOME_SETTINGS" in home,
      "Home Settings must be the first real target")
check("guideAnchor(AerixGuideState.ACCOUNTS_OPEN)" in nav and
      "onTargetTapped(AerixGuideState.ACCOUNTS_OPEN)" in nav,
      "the persistent Accounts rail button must be the highlighted account entry")
check("guideAnchor(AerixGuideState.WALLPAPERS_TAB)" in settings and
      "onTargetTapped(AerixGuideState.WALLPAPERS_TAB)" in settings,
      "Wallpapers tab must be a highlighted, tappable target")
check("guideAnchor(AerixGuideState.GAME_TAB)" in settings and
      "onTargetTapped(AerixGuideState.GAME_TAB)" in settings,
      "Game tab must be the highlighted, tappable tutorial target")
game_tab = settings[settings.index("private fun GameTabContent"):settings.index("// 3. Java tab")]
java_tab = settings[settings.index("private fun JavaManageTabContent"):settings.index("// 4. Launcher tab")]
check("guideAnchor(AerixGuideState.RAM_ALLOCATION)" in game_tab and
      "onTargetTapped(AerixGuideState.RAM_ALLOCATION)" in game_tab,
      "RAM allocation must be highlighted and advance inside Game settings")
check("mcl_memory_allocation" in game_tab and "mcl_memory_allocation" not in java_tab,
      "the RAM tutorial target must resolve to Game settings, not Java settings")
check("guideAnchor(AerixGuideState.WALLPAPER_PICK)" in wallpapers and
      "onTargetTapped(AerixGuideState.WALLPAPER_PICK)" in wallpapers,
      "choosing a wallpaper must be a real highlighted tutorial action")
check("guideAnchor(AerixGuideState.ACCOUNT_METHODS)" in accounts and
      "onTargetTapped(AerixGuideState.ACCOUNT_METHODS)" in accounts,
      "account creation methods must be highlighted and actionable")
check("guideAnchor(AerixGuideState.ABOUT_TAB)" in settings and
      "onTargetTapped(AerixGuideState.ABOUT_TAB)" in settings,
      "About tab must be a highlighted, tappable target")
check("guideKey = AerixGuideState.UPDATES_CHECK" in settings and
      "onTargetTapped(it)" in updater,
      "the update checker must be connected to the guide")
check("AerixGuideState.onTargetTapped(AerixGuideState.CREATE_INSTANCE)" in nav,
      "Create Instance must advance on the actual rail tap")
check("onTargetTapped(AerixGuideState.MINECRAFT_VERSION)" in create,
      "selecting a Minecraft version must advance the guide")
check("onTargetTapped(AerixGuideState.LOADER)" in create,
      "selecting a mod loader must advance the guide")
check("guideAnchor(AerixGuideState.INSTALL_VERSION)" in create and
      "AerixGuideState.installCompleted()" in create,
      "installation must be highlighted and completed from the real installer result")
check("onTargetTapped(AerixGuideState.HOME_RETURN)" in nav,
      "the last target must return to Home and complete the guide")

if problems:
    print("tutorial guide smoke: FAILED")
    for problem in problems:
        print("  -", problem)
    sys.exit(1)

print("tutorial guide smoke: 14 real targets, persisted skip/start and install-gated completion")
