"""Regression checks for launcher website routing and shared stable-update UI."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
launcher = (JAVA / "aerix/ui/AerixLauncherScreen.kt").read_text()
navigator = (JAVA / "aerix/bridge/PojavNavigator.kt").read_text()
about = (JAVA / "aerix/ui/screens/AboutScreen.kt").read_text()
settings = (JAVA / "aerix/ui/screens/SettingsScreen.kt").read_text()
services = (JAVA / "aerix/ui/screens/OtherReleasesScreen.kt").read_text()
presence = (JAVA / "aerix/discord/AerixDiscordPresence.kt").read_text()
updater = (JAVA / "aerix/bridge/LauncherUpdater.kt").read_text()
policy = (JAVA / "aerix/bridge/LauncherUpdatePolicy.kt").read_text()
notice_host = (JAVA / "aerix/ui/screens/LauncherUpdateNoticeHost.kt").read_text()
dialog = (JAVA / "aerix/ui/screens/LauncherUpdateDialog.kt").read_text()
manual_button = (JAVA / "aerix/ui/screens/LauncherUpdateCheckButton.kt").read_text()

# The launcher root mounts automatic notices; the host polls only while resumed.
assert "LauncherUpdateNoticeHost(activity)" in launcher
assert "repeatOnLifecycle(Lifecycle.State.RESUMED)" in notice_host
assert "LauncherUpdateNotices.checkIfDue()" in notice_host
assert "LauncherUpdateDialog(activity, automatic = true" in notice_host
assert "LauncherUpdateNotices.shouldOffer(" in notice_host

# Settings and FahimNodes Services share the same safe manual update dialog.
assert "LauncherUpdateCheckButton(" in settings
assert "LauncherUpdateCheckButton(" in services
assert 'label = "Check FN LAUNCHER Updates"' in services
assert "LauncherUpdateDialog(" in manual_button
assert "automatic = false" in manual_button
assert "if (!automatic) updater.check()" in dialog
assert 'Text("Download update")' in dialog
assert "onDismissRequest = dismiss" in dialog

# Update lookup, archive checksum, package identity and Android signer validation remain active.
assert 'releases/latest' in updater
assert "FastDownload.download(" in updater
assert "Update checksum verification failed" in updater
assert "validate(app, target, update)" in updater
assert "Update signing certificate does not match the installed launcher" in updater
assert "LauncherUpdatePolicy.canInstallOver(" in updater
assert "file.fnlaunchr.top" in updater

# About links go to the dedicated launcher website; Discord keeps its own invite.
assert 'LAUNCHER_WEBSITE_URL = "https://launcher.fahimnodes.top"' in navigator
assert "fun openWebsite(activity: FragmentActivity) = openUrl(activity, LAUNCHER_WEBSITE_URL)" in navigator
assert "PojavNavigator.openWebsite(activity)" in about
assert "PojavNavigator.openWebsite(activity)" in settings
assert 'FAHIMNODES_WEBSITE_URL = "https://launcher.fahimnodes.top"' in presence
assert 'FAHIMNODES_DISCORD_URL = "https://dc.gg/Fahimnodes"' in presence
assert 'activity.put("details_url", FAHIMNODES_WEBSITE_URL)' in presence
assert 'activity.put("state_url", FAHIMNODES_DISCORD_URL)' in presence
assert 'assets.put("small_url", FAHIMNODES_WEBSITE_URL)' in presence
assert '.put("label", "About FN LAUNCHER")' in presence
assert '.put("label", "Join FahimNodes Discord")' in presence

# The services page exposes both destinations and a concise launcher feature summary.
assert 'PojavNavigator.openUrl(activity, "https://hub.fahimnodes.top")' in services
assert "FN LAUNCHER features" in services
assert "Eleven renderer options" in services
assert "Discord Rich Presence" in services

print("launcher_update_and_links_smoke: automatic/manual updates and website routing passed")
