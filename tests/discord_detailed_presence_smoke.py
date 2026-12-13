#!/usr/bin/env python3
"""Regression checks for Discord Rich Presence server, Fast Client logo and modpack separation."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
presence = (SRC / "aerix/discord/AerixDiscordPresence.kt").read_text()
monitor = (SRC / "aerix/discord/GameDiscordPresenceMonitor.kt").read_text()
receiver = (SRC / "aerix/social/SocialNotificationReceiver.kt").read_text()
game = (SRC / "game/GameActivity.java").read_text()
manifest = (ROOT / "app_pojavlauncher/src/main/AndroidManifest.xml").read_text()
card = (SRC / "aerix/discord/AerixDiscordPresenceCard.kt").read_text()

# Fast Client metadata selects the owner's uploaded First-client.jpg brand image.
assert "First-client.jpg" in presence
assert "FAST_CLIENT_LOGO_URL" in presence
assert "val clientLogoUrl = if (usingFastClient) FAST_CLIENT_LOGO_URL else FN_LOGO_URL" in presence
assert 'isFastClientInstance -> "Fast Client"' in monitor
assert "isFastClientInstance -> AerixDiscordPresence.FAST_CLIENT_LOGO_URL" in monitor

# Server favicon must stay the large artwork; the client logo is the secondary badge.
asset_section = presence.split("val assets = JSONObject()", 1)[1].split('val sig =', 1)[0]
assert asset_section.index("validServerIcon != null -> {") < asset_section.index("            else -> {")
server_branch = asset_section.split("validServerIcon != null -> {", 1)[1].split("            else -> {", 1)[0]
assert 'assets.put("large_image", validServerIcon)' in server_branch
assert 'assets.put("small_image", clientLogoUrl)' in server_branch

# Without a server favicon, the selected client brand is used as the large image.
fallback_branch = asset_section.split("            else -> {", 1)[1]
assert 'assets.put("large_image", clientLogoUrl)' in fallback_branch
assert "activeModpackIconUrl" not in asset_section

# Live monitor still extracts server icons, worlds, activity and recording state.
assert "https://api.mcsrvstat.us/icon/" in monitor
assert "readServerListNames(" in monitor
assert "isLocalOrLanAddress(" in monitor
assert "LogActivityTracker" in monitor
assert "RecordingState.isActive()" in monitor

# Game -> launcher process broadcast carries server and instance metadata.
assert "ACTION_DISCORD_GAME_UPDATE" in receiver
assert "handleGameBroadcast(" in receiver
assert "ACTION_DISCORD_GAME_UPDATE" in manifest
assert "AerixDiscordPresence.onGameStarted(\n                    this,\n                    instance," in game
assert "AerixDiscordPresence.onGameDestroyed(this)" in game
assert "Server art" in card

print("Discord server icon and Fast Client brand separation checks passed")
