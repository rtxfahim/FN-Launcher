"""Regression test: every client uses Minecraft's catalog identity and the FN badge."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/aerix/discord"
source = (BASE / "AerixDiscordPresence.kt").read_text()

minecraft_id = re.search(
    r'const val OFFICIAL_MINECRAFT_APPLICATION_ID\s*=\s*(\d+)L', source
).group(1)
assert minecraft_id == "1402418491272986635"

activity_start = source.index("private fun sendActivity()")
activity_end = source.index("\n    private fun send(frame:", activity_start)
activity = source[activity_start:activity_end]
assert 'val cardName = if (usingGamePresence) gameCardName else "FN LAUNCHER"' in activity
assert 'val gameCardName = if (usingFastClient) "Fast Client" else "Minecraft"' in activity
assert 'val gameCardName = if (usingFastClient) "Fast Client" else "Minecraft"' in activity
assert '"Minecraft in FN LAUNCHER"' not in activity
assert 'val usingFastClient =' in activity
assert 'selectedModpackName?.equals("Fast Client", ignoreCase = true)' in activity
assert 'val clientLogoUrl = if (usingFastClient) FAST_CLIENT_LOGO_URL else FN_LOGO_URL' in activity
assert 'val statusDisplayType = if (usingGamePresence) 0 else 2' in activity
assert '.put("status_display_type", statusDisplayType)' in activity
assert 'assets.put("small_image", clientLogoUrl)' in activity
assert 'assets.put("large_image", FAST_CLIENT_LOGO_URL)' in activity
assert 'assets.put("small_image", FN_LOGO_URL)' in activity

# Keep the old IDs recognized only for clearing activity cards left by previous builds.
legacy = source[source.index("private fun isGamePresenceApp"):source.index("private fun resolveDesiredAppId")]
assert "FN_MINECRAFT_APPLICATION_ID" in legacy
assert "FAST_CLIENT_APPLICATION_ID" in legacy

print("discord_presence_logo_smoke: all checks passed")
