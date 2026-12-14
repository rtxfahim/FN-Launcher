#!/usr/bin/env python3
"""Regression checks for manual GUI hide and external keyboard/mouse auto-hide."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"
game = (BASE / "game/GameActivity.java").read_text()
layout = (BASE / "customcontrols/ControlLayout.java").read_text()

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
                return source[start:idx + 1]
    raise AssertionError(f"Unbalanced braces for {signature!r}")

# Internal/virtual Android input devices must not be mistaken for a connected accessory.
external_check = block_of(game, "private boolean isExternalPhysicalInputDevice(InputDevice device)")
assert "device == null || device.isVirtual()" in external_check
assert "Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || device.isExternal()" in external_check

device_scan = block_of(game, "private boolean hasPhysicalKeyboardOrMouse()")
assert "isExternalPhysicalInputDevice(device)" in device_scan
assert "InputDevice.SOURCE_KEYBOARD" in device_scan
assert "InputDevice.SOURCE_MOUSE" in device_scan

# Key and mouse events are also required to come from a real external device.
assert "isExternalPhysicalInputDevice(device)" in block_of(game, "private boolean isPhysicalKeyboardEvent(KeyEvent event)")
assert "isExternalPhysicalInputDevice(device)" in block_of(game, "private boolean isPhysicalMouseEvent(MotionEvent event)")

# A screen touch only restores controls when an external keyboard/mouse is truly connected.
touch = block_of(game, "private void showTouchControlsForScreenTouch()")
assert "if (!hasPhysicalKeyboardOrMouse())" in touch
assert "refreshAutoTouchControlsForHardware();" in touch
assert touch.index("if (!hasPhysicalKeyboardOrMouse())") < touch.index("mControlLayout.setControlVisible(true)")

# The GUI button remains the player's manual on/off switch for touch-only play.
toggle = block_of(layout, "public void toggleControlVisible()")
assert "mControlVisible = !mControlVisible;" in toggle
assert "setControlVisible(mControlVisible);" in toggle
visibility = block_of(layout, "public void setControlVisible(boolean isVisible)")
assert "mControlVisible = isVisible;" in visibility
assert "boolean hardwareOnlyToggle" in visibility

print("game_controls_visibility_smoke: all checks passed")
