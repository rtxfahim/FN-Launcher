#!/usr/bin/env python3
"""Static guardrails for the FN Launcher low-memory game-session profile."""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def read(relative: str) -> str:
    path = ROOT / relative
    if not path.is_file():
        raise AssertionError(f"missing source file: {relative}")
    return path.read_text(encoding="utf-8")


memory = read(
    "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/utils/jre/InstanceMemory.java"
)
assert "deviceRamMb * 3 / 8" in memory, "32-bit heap must scale with physical RAM"
assert "Math.min(768" in memory, "32-bit heap must be capped at 768 MiB"

preferences = read(
    "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/prefs/LauncherPreferences.java"
)
assert "if (is32BitsDevice()) return 640;" in preferences, (
    "32-bit devices need the conservative 640 MiB default"
)

runner = read(
    "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/utils/jre/JavaRunner.java"
)
assert 'userArguments.add("-Xss768k")' in runner, "low-memory threads need smaller stacks"
assert "Math.min(2, availableProcessors)" in runner, (
    "low-memory devices must not spawn CPU-sized Minecraft worker pools"
)
assert "Architecture.is32BitsDevice());" in runner, (
    "32-bit runtime must request the Serial GC policy"
)

game_runner = read(
    "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/utils/jre/GameRunner.java"
)
assert "deviceRamMb <= 4096 || Architecture.is32BitsDevice()" in game_runner, (
    "all 32-bit and <=4 GiB devices must enable the low-memory profile"
)

gc = read(
    "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/utils/jre/JvmGcTuning.java"
)
assert 'args.add("-XX:+UseSerialGC")' in gc, "Serial GC policy is missing"
assert "hasExplicitGcArg(args)" in gc, "explicit user GC selection must be preserved"

activity = read(
    "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/game/GameActivity.java"
)
assert "recordGameMemoryPressure(level)" in activity, (
    "Android memory pressure must be recorded before process reclamation"
)
assert "android.os.Debug.getPss()" in activity, "game process PSS diagnostics are missing"
assert "largestFreeAddressBlock=" in activity, (
    "32-bit address-space fragmentation diagnostics are missing"
)

print("Low-end runtime stability smoke test passed")
