#!/usr/bin/env python3
"""Regression guard: preserve an explicitly saved global renderer choice."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
listener = (ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/lifecycle/ContextAwareDoneListener.java").read_text()
activity = (ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/game/GameActivity.java").read_text()
renderer = (ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/game/renderer/GameRenderer.java").read_text()
runner = (ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/utils/jre/GameRunner.java").read_text()

assert 'DEFAULT_PREF.contains("renderer")' in listener
assert 'INTENT_GLOBAL_RENDERER_EXPLICIT, explicitGlobalRenderer' in listener
assert 'getBooleanExtra(INTENT_GLOBAL_RENDERER_EXPLICIT, false)' in activity
assert 'instanceRenderer || explicitGlobalRenderer' in activity
assert 'new GameRenderer(resolvedRenderer, rendererSelectionRequired)' in activity
assert 'public boolean isRendererSelectionRequired()' in renderer
assert runner.count('!gameRenderer.isRendererSelectionRequired()') >= 2
assert 'int message = gameRenderer.isRendererSelectionRequired()' in runner
print("Global renderer selection regression checks passed.")
