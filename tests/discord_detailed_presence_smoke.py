#!/usr/bin/env python3
"""Regression checks for official Minecraft identity, server art and launcher attribution."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
presence = (SRC / "aerix/discord/AerixDiscordPresence.kt").read_text()
monitor = (SRC / "aerix/discord/GameDiscordPresenceMonitor.kt").read_text()
receiver = (SRC / "aerix/social/SocialNotificationReceiver.kt").read_text()
game = (SRC / "game/GameActivity.java").read_text()
manifest = (ROOT / "app_pojavlauncher/src/main/AndroidManifest.xml").read_text()
card = (SRC / "aerix/discord/AerixDiscordPresenceCard.kt").read_text()


def block_of(source: str, signature: str) -> str:
    start = source.index(signature)
    open_brace = source.index("{", start)
    depth = 0
    for idx in range(open_brace, len(source)):
        if source[idx] == "{":
            depth += 1
        elif source[idx] == "}":
            depth -= 1
            if depth == 0:
                return source[open_brace:idx + 1]
    raise AssertionError(f"Unbalanced braces for {signature!r}")


# Any in-game client, including Fast Client/modpacks, uses Discord's Minecraft game identity.
assert "OFFICIAL_MINECRAFT_APPLICATION_ID = 1402418491272986635L" in presence
resolver = block_of(presence, "private fun resolveDesiredAppId(): Long?")
assert "OFFICIAL_MINECRAFT_APPLICATION_ID" in resolver
assert "activeModpackName" not in resolver
assert "FAST_CLIENT_APPLICATION_ID" not in resolver
assert 'val cardName = if (usingGamePresence) "Minecraft" else "FN LAUNCHER"' in presence
assert '.put("name", cardName)' in presence
assert '$details · via FN LAUNCHER' in presence

# Without a live server favicon the official Minecraft cover is left to Discord's game catalog.
activity = block_of(presence, "private fun sendActivity()")
assert "val validServerIcon = activeServerIconUrl?.takeIf { inGameMode" in activity
assert 'assets.put("large_image", validServerIcon)' in activity
assert 'assets.put("small_image", clientLogoUrl)' in activity
game_art_branch = activity.split("usingGamePresence -> {", 1)[1].split("            else -> {", 1)[0]
assert "official cover art" in game_art_branch
assert 'assets.put("large_image"' not in game_art_branch
assert 'assets.put("small_text", "via FN LAUNCHER · $stackCaption".take(128))' in game_art_branch

# When a server icon is available, it is the large art and the FN logo remains the small badge.
server_branch = activity.split("validServerIcon != null -> {", 1)[1].split("            usingGamePresence -> {", 1)[0]
assert 'assets.put("large_image", validServerIcon)' in server_branch
assert 'assets.put("small_image", clientLogoUrl)' in server_branch

# Live game monitoring and cross-process broadcasts still carry current server/world state.
assert "https://api.mcsrvstat.us/icon/" in monitor
assert "readServerListNames(" in monitor
assert "isLocalOrLanAddress(" in monitor
assert "LogActivityTracker" in monitor
assert "RecordingState.isActive()" in monitor
assert "ACTION_DISCORD_GAME_UPDATE" in receiver
assert "handleGameBroadcast(" in receiver
assert "ACTION_DISCORD_GAME_UPDATE" in manifest
assert "AerixDiscordPresence.onGameStarted(\n                    this,\n                    instance," in game
assert "AerixDiscordPresence.onGameDestroyed(this)" in game
assert "Minecraft as your Discord game" in card

print("discord_detailed_presence_smoke: all checks passed")
