#!/usr/bin/env python3
"""Verify game controls and overlays are laid out inside the reserved notch safe area."""
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
activity = (JAVA / "game/GameActivity.java").read_text()
layout = ROOT / "app_pojavlauncher/src/main/res/layout/activity_basemain.xml"
xml = ET.parse(layout).getroot()

content_frame = next(
    (node for node in xml.iter() if node.attrib.get("{http://schemas.android.com/apk/res/android}id") == "@+id/content_frame"),
    None,
)
assert content_frame is not None, "the game content frame must own the shared safe viewport"

required_layers = {
    "@+id/main_control_layout",
    "@+id/aerix_client_overlay",
    "@+id/game_menu_overlay",
    "@+id/main_fps_view",
    "@+id/mainLoggerView",
}
content_layer_ids = {
    node.attrib.get("{http://schemas.android.com/apk/res/android}id")
    for node in content_frame.iter()
}
assert required_layers.issubset(content_layer_ids), "all touch controls and game overlays must share content_frame"

assert "mGameContentFrame = findViewById(R.id.content_frame)" in activity
assert "mGameContentFrame.setClipToPadding(true)" in activity
assert "mGameContentFrame.setClipChildren(true)" in activity
assert "mGameContentFrame.setBackgroundColor(Color.BLACK)" in activity
assert "mGameContentFrame.setPadding(left, top, right, bottom)" in activity
assert "drawerLayout.setPadding(0, 0, 0, 0)" in activity
assert "!LauncherPreferences.PREF_IGNORE_NOTCH && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R" in activity
assert "insetTypes |= WindowInsetsCompat.Type.displayCutout()" in activity
assert "ViewCompat.requestApplyInsets(getWindow().getDecorView())" in activity
assert "return super.shouldIgnoreNotch();" in activity

print("Game safe-area smoke: surface, controls and overlays are inset together when notch is reserved")
