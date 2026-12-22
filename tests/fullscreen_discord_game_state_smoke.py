#!/usr/bin/env python3
"""Regression checks for fullscreen persistence and per-session Discord game state."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
game = (JAVA / "game/GameActivity.java").read_text()
preferences = (JAVA / "aerix/bridge/AerixPreferences.kt").read_text()
presence = (JAVA / "aerix/discord/AerixDiscordPresence.kt").read_text()
monitor = (JAVA / "aerix/discord/GameDiscordPresenceMonitor.kt").read_text()
client = (JAVA / "aerix/client/AerixClientOverlayView.kt").read_text()
card = (JAVA / "aerix/discord/AerixDiscordPresenceCard.kt").read_text()
version = (ROOT / "version.properties").read_text()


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


# The launcher's fullscreen switch is stored under one key and GameActivity must load it
# before BaseActivity reads setFullscreen() in super.onCreate().
assert 'const val KEY_FULL_SCREEN = "launcherFullScreen"' in preferences
assert 'fullScreen = p.getBoolean(KEY_FULL_SCREEN, true)' in preferences
assert 'edit { putBoolean(KEY_FULL_SCREEN, value) }' in preferences
assert game.index("AerixPreferences.INSTANCE.init(getApplicationContext())") < game.index("super.onCreate(savedInstanceState)")
fullscreen = block_of(game, "public boolean setFullscreen()")
assert "AerixPreferences.INSTANCE.getFullScreen()" in fullscreen
assert "if (setFullscreen())" in game
assert "view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE)" in game

# Discord's profile/application identity is Minecraft, while its rich card keeps the selected
# client title. Do not relabel every client as Minecraft.
assert "OFFICIAL_MINECRAFT_APPLICATION_ID = 1402418491272986635L" in presence
assert "1410791091501928458L" not in presence
activity = block_of(presence, "private fun sendActivity()")
assert 'val gameCardName = if (usingFastClient) "Fast Client" else "Minecraft"' in activity
assert 'val gameCardName = if (usingFastClient) "Fast Client" else "Minecraft"' in activity
assert 'val cardName = if (usingGamePresence) gameCardName else "FN LAUNCHER"' in activity
assert '.put("name", cardName)' in activity
assert 'val titleLine = if (usingGameApp) "Minecraft" else "FN LAUNCHER"' in card

# New launches do not replay old latest.log history or reuse a previous session timestamp.
start = block_of(monitor, "fun start(context: Context, instance: Instance?, rawVersion: String?, launchServer: String?)")
assert 'File(it, "logs/latest.log")' in start
assert 'logOffset = existingLog?.takeIf { it.isFile }?.length() ?: 0L' in start
assert "clientUiPageOverride = null" in start
assert "tracker = LogActivityTracker(serverNamesCache)" in start
new_game = block_of(presence, "fun onGameStarted(\n        context: Context?,\n        instance: Instance?")
assert "gameStartedAtCache = System.currentTimeMillis()" in new_game
assert "gameInstanceCache = meta.instanceName" in new_game
assert "gameVersionCache = meta.mcVersion" in new_game

# Current in-game menu/settings page travels across the process boundary to Rich Presence.
assert "val clientUiPage: String? = null" in monitor
assert "fun setClientUiPage(context: Context, page: String?)" in monitor
assert "state.clientUiPage.orEmpty()" in monitor
assert "EXTRA_CLIENT_UI_PAGE" in presence
assert "putExtra(EXTRA_CLIENT_UI_PAGE, activityState.clientUiPage)" in presence
assert "clientUiPage = clientUiPage" in presence
assert "activity.clientUiPage" in block_of(presence, "internal fun formatInGamePresence(")
assert 'setInGameUiPage(this, "Main Menu")' in game
assert 'GameActivity.this, "Settings"' in game
assert '"Main Menu"' in client
assert '"Settings"' in client
assert "syncDiscordClientPage()" in client

assert re.search(r"(?m)^versionName=\d+\.\d+\.\d+$", version), "version.properties must declare a semantic version"
print("fullscreen_discord_game_state_smoke: all checks passed")
