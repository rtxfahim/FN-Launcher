#!/usr/bin/env python3
"""Keep selected video/GIF/procedural wallpapers animated on 32-bit and low-RAM phones."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/aerix"
BG = (SRC / "components/AerixBackground.kt").read_text()
MEDIA = (SRC / "components/MediaWallpapers.kt").read_text()
ANIMATIONS = (SRC / "components/AerixAnimations.kt").read_text()
THEME_MOTION = (ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/aerix/theme/ThemeMotion.kt").read_text()

problems = []


def check(condition, message):
    if not condition:
        problems.append(message)


# Low-end device detection may still suppress decorative UI motion, but wallpaper playback has
# its own preference/system switch and must not inherit the !lowEndDevice condition.
check("fun rememberWallpaperEnabled(): Boolean" in THEME_MOTION,
      "ThemeMotion needs a wallpaper-specific motion switch")
wallpaper_policy = THEME_MOTION.split("fun rememberWallpaperEnabled(): Boolean", 1)[-1].split("\n    }", 1)[0]
check("preference && rememberSystemAllowsMotion()" in wallpaper_policy,
      "wallpaper motion must respect the user/system animation switch")
check("!AerixPreferences.lowEndDevice" in THEME_MOTION.split("fun rememberWallpaperEnabled", 1)[0],
      "decorative UI motion should remain disabled on low-end devices")
check("ThemeMotion.rememberWallpaperEnabled()" in BG,
      "AerixBackground must use the low-end-independent wallpaper motion policy")

# Bundled video must attempt real playback on low-end devices; the poster is only a decoder-error fallback.
bundled_start = BG.index("if (AerixThemeManager.isBundledClipId(id))")
bundled_end = BG.index("// An imported wallpaper is played", bundled_start)
bundled = BG[bundled_start:bundled_end]
check("RawVideoWallpaper(" in bundled and "motion = motion" in bundled,
      "bundled video wallpapers must always try the video player")
check("if (lowEnd)" not in bundled,
      "low-end mode must not replace bundled videos with posters")
check("if (bundledVideoFailed)" in bundled and "onError = { bundledVideoFailed = true }" in bundled,
      "a poster should remain available only if video decoding actually fails")

# Imported MP4/GIF/WebP must use the same motion policy and may fall back to a still only after a decode error.
imported_start = BG.index("if (AerixThemeManager.isClipId(id))")
imported_end = BG.index("// An animated wallpaper is drawn", imported_start)
imported = BG[imported_start:imported_end]
check("MediaWallpaper(" in imported and "motion = motion" in imported,
      "imported video and animated image wallpapers must not be paused by low-end detection")
check("onError = { importedMediaFailed = true }" in imported,
      "failed media decoders should have a graceful still-preview fallback")

# Procedural scenes stay animated on low-end, with a lower frame rate and reduced overlays.
scene_start = BG.index("if (animation != null)")
scene_end = BG.index("val bitmap = image", scene_start)
scene_branch = BG[scene_start:scene_end]
check("AnimatedScene(" in scene_branch and "lowEnd = lowEnd" in scene_branch,
      "procedural wallpapers should use the adaptive animated renderer")
check("paintScenePreview" not in scene_branch and "if (lowEnd)" not in scene_branch,
      "low-end procedural wallpapers must not be force-rendered as still frames")
check("val frameIntervalMs = if (lowEnd) 40L else 16L" in ANIMATIONS,
      "low-end procedural animation should be throttled to 25 fps")
check("if (!lowEnd)" in ANIMATIONS and "WallpaperParticleLayer(" in ANIMATIONS and "WallpaperLightLayer(" in ANIMATIONS,
      "low-end procedural animation should skip the expensive particle and light overlays only")

# GIFs must animate on the complete minSdk range (23+), not only Android 9+.
check("Build.VERSION.SDK_INT < Build.VERSION_CODES.P" in MEDIA and
      "file.extension.equals(\"gif\", ignoreCase = true)" in MEDIA,
      "pre-Android-9 GIFs need the Movie compatibility renderer")
check("Movie.decodeStream" in MEDIA and "current.setTime" in MEDIA and "postInvalidateDelayed(40L)" in MEDIA,
      "the legacy GIF renderer must decode and advance frames at a low-end-friendly rate")
check("AnimatedImageDrawable.REPEAT_INFINITE" in MEDIA,
      "modern animated GIF/WebP drawables must loop continuously")

if problems:
    print("low-end wallpaper smoke: FAILED")
    for problem in problems:
        print("  -", problem)
    sys.exit(1)

print("low-end wallpaper smoke: video/GIF/procedural motion retained with reduced-cost rendering")
