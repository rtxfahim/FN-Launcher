#!/usr/bin/env python3
"""Smoke checks for the bundled FN LAUNCHER intro video."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "app_pojavlauncher/src/main/res/raw/fn_loading_intro.mp4"
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"

assert RAW.is_file(), "FN loading video must be bundled in the APK"
assert RAW.stat().st_size == 1563983, "FN loading video does not match the uploaded file"
assert RAW.read_bytes()[:32][4:8] == b"ftyp", "FN loading video must be a valid MP4"

gradle = (ROOT / "app_pojavlauncher/build.gradle").read_text()
assert "noCompress += 'mp4'" in gradle

test_storage = (JAVA / "TestStorageActivity.java").read_text()
assert "LauncherActivity.EXTRA_PLAY_INTRO" in test_storage
assert "overridePendingTransition(0, 0)" in test_storage

launcher = (JAVA / "LauncherActivity.java").read_text()
assert "EXTRA_PLAY_INTRO" in launcher
assert "shouldPlayIntroOnLaunch" in launcher
assert "isLauncherIconLaunch(intent)" in launcher, "Opening the app icon must play the FN intro"
assert "Intent.ACTION_MAIN.equals(intent.getAction())" in launcher
assert "intent.hasCategory(Intent.CATEGORY_LAUNCHER)" in launcher
assert "AerixIntroController" in launcher
assert "mIntroController.onPause()" in launcher and "mIntroController.onDestroy()" in launcher

intro = (JAVA / "aerix/ui/AerixIntroSplash.kt").read_text()
assert "TextureView" in intro and "MediaPlayer" in intro
assert "R.raw.fn_loading_intro" in intro, "The bundled FN video must be the intro source"
assert "R.raw.aerix_intro" not in intro, "The old Aerix intro must not be used"
assert "prepareAsync()" in intro
assert "MEDIA_INFO_VIDEO_RENDERING_START" in intro
assert "R.drawable.fn_app_logo" not in intro, "The intro must not show a logo before the video"
assert "visibility = View.GONE" in intro, "The video must be the only splash visual"
assert "AerixIntroState" in intro

splash_theme = (ROOT / "app_pojavlauncher/src/main/res/values/aerix_themes.xml").read_text()
assert 'android:windowSplashScreenAnimatedIcon">@drawable/aerix_splash' in splash_theme, "Android system splash must not show the app icon"

screen = (JAVA / "aerix/ui/AerixLauncherScreen.kt").read_text()
assert "AerixIntroState.active" in screen
bg = (JAVA / "aerix/components/AerixBackground.kt").read_text()
assert "AerixIntroState.active" in bg

print("FN bundled intro splash smoke checks passed")
