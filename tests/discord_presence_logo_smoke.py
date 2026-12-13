"""Regression test: Fast Client Discord art uses First-client.jpg and preserves server favicon priority."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/aerix/discord"
source = (BASE / "AerixDiscordPresence.kt").read_text()

fn_logo = re.search(r'const val FN_LOGO_URL\s*=\s*\n?\s*"([^"]+)"', source).group(1)
assert fn_logo.endswith("/All-fn-logo.png")
fast_logo = re.search(r'const val FAST_CLIENT_LOGO_URL\s*=\s*"([^"]+)"', source).group(1)
expected = "https://raw.githubusercontent.com/rtxfahim/FN-Launcher/fahimnodes-branding/First-client.jpg"
assert fast_logo == expected

uploaded = (ROOT / "First-client.jpg").read_bytes()
bundled = (ROOT / "app_pojavlauncher/src/main/res/drawable-nodpi/fn_first_client.jpg").read_bytes()
assert uploaded == bundled
assert len(uploaded) > 100_000

activity = source.split("private fun sendActivity()", 1)[1].split("private fun send(frame:", 1)[0]
assert "val clientLogoUrl = if (usingFastClient) FAST_CLIENT_LOGO_URL else FN_LOGO_URL" in activity

# Server is intentionally checked before the client fallback: its own icon remains the main image.
server_branch = activity.split("validServerIcon != null -> {", 1)[1].split("            else -> {", 1)[0]
assert 'assets.put("large_image", validServerIcon)' in server_branch
assert 'assets.put("small_image", clientLogoUrl)' in server_branch
assert 'if (usingFastClient) "FAST CLIENT · $stackCaption"' in server_branch

fallback_branch = activity.split("            else -> {", 1)[1]
assert 'assets.put("large_image", clientLogoUrl)' in fallback_branch
assert "if (usingFastClient)" in fallback_branch
assert "activeModpackIconUrl" not in activity
assert "fastclient_instance.png" not in fast_logo

monitor = (BASE / "GameDiscordPresenceMonitor.kt").read_text()
assert "isFastClientInstance" in monitor
assert 'isFastClientInstance -> "Fast Client"' in monitor
assert "isFastClientInstance -> AerixDiscordPresence.FAST_CLIENT_LOGO_URL" in monitor
print("Fast Client Discord logo and server icon routing checks passed")
