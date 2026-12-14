#!/usr/bin/env python3
"""Regression checks for Discord Rich Presence session ownership and exit grace."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
presence = (SRC / "aerix/discord/AerixDiscordPresence.kt").read_text()
receiver = (SRC / "aerix/social/SocialNotificationReceiver.kt").read_text()
card = (SRC / "aerix/discord/AerixDiscordPresenceCard.kt").read_text()


def block_of(source: str, signature: str) -> str:
    start = source.index(signature)
    open_brace = source.index("{", start)
    depth = 0
    for idx in range(open_brace, len(source)):
        ch = source[idx]
        if ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0:
                return source[open_brace:idx + 1]
    raise AssertionError(f"Unbalanced braces for {signature!r}")


# 1. Both launcher and game exit use a 5m30s grace period.
assert "internal const val LAUNCHER_EXIT_GRACE_MS = 5 * 60_000L + 30_000L" in presence
assert "internal const val GAME_EXIT_GRACE_MS = 5 * 60_000L + 30_000L" in presence

# 2. A game Activity going to the background is NOT a game exit. It keeps owner=game
#    and clears any stale elapsed-exit marker, so a long Discord session cannot clear it.
on_game_stopped = block_of(presence, "fun onGameStopped(context: Context?)")
assert "GameDiscordPresenceMonitor.pause()" not in on_game_stopped
assert "GameDiscordPresenceMonitor.stop()" not in on_game_stopped
assert 'disk.owner == "game"' in on_game_stopped
assert "disk.copy(exitedAtElapsedMs = 0L)" in on_game_stopped
assert "onGameStoppedInternal" not in on_game_stopped
assert "ACTION_DISCORD_SCHEDULE_CLEAR" not in on_game_stopped

# 3. Only a destroyed game Activity / task exit starts the delayed game-exit grace.
on_game_destroyed = block_of(presence, "fun onGameDestroyed(context: Context?)")
assert "GameDiscordPresenceMonitor.stop()" in on_game_destroyed
assert "onGameStoppedInternal(context, immediate = false)" in on_game_destroyed

on_process_exiting = block_of(presence, "fun onProcessExiting(")
assert "GameDiscordPresenceMonitor.stop()" in on_process_exiting
assert "onGameStoppedInternal(app, immediate = false)" in on_process_exiting

# 4. Launcher exit retains owner=launcher and schedules a delayed clear. Returning resets it.
on_launcher_stopped = block_of(presence, "fun onLauncherStopped(context: Context?)")
assert 'owner = "launcher"' in on_launcher_stopped
assert 'scheduleGraceClear(app, expectedOwner = "launcher", delayMs = LAUNCHER_EXIT_GRACE_MS)' in on_launcher_stopped

on_launcher_started = block_of(presence, "fun onLauncherStarted(context: Context?)")
assert "invalidatePendingClear()" in on_launcher_started
assert "exitedAtElapsedMs = 0L" in on_launcher_started

# 5. A game or launcher resumed before the grace expires can reclaim presence.
in_launcher = block_of(presence, "fun inLauncher(section: String?)")
assert "disk.exitedAtElapsedMs > 0L" in in_launcher

# 6. Removing the task from Recents also observes the grace period instead of clearing now.
on_swiped = block_of(presence, "fun onAppSwipedFromRecents(")
assert "scheduleGraceClear(app, expectedOwner = disk.owner, delayMs = delayMs)" in on_swiped
assert "disk.copy(owner = \"none\"" not in on_swiped

# 7. Delayed receiver path never holds goAsync() for the multi-minute wait.
sched_branch = block_of(receiver, "AerixDiscordPresence.ACTION_DISCORD_SCHEDULE_CLEAR ->")
assert "EXTRA_DELAY_MS" in sched_branch
assert "if (delayMs > 0L)" in sched_branch
assert sched_branch.index("if (delayMs > 0L)") < sched_branch.index("val pending = goAsync()")

# 8. Discord RPC reconnection continues for as long as a launcher/game session owns presence.
on_disconnected = block_of(presence, "override fun onServiceDisconnected(name: ComponentName?)")
assert "scheduleReconnect(app)" in on_disconnected
schedule_reconnect = block_of(presence, "private fun scheduleReconnect(app: Context)")
assert "MAX_RECONNECT_DELAY_MS" in schedule_reconnect
assert "1L shl exponent" in schedule_reconnect
assert "MAX_RECONNECT_ATTEMPTS" not in presence
assert "reconnectAttempts <" not in presence

# 9. Dead Binder cleanup remains present and Rich Presence card documents the grace period.
assert "isBinderAlive == true" in presence
assert "Activity stays visible for a few minutes after leaving" in card

print("discord_presence_grace_period_smoke: all checks passed")
