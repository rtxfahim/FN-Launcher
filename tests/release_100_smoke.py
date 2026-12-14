#!/usr/bin/env python3
"""FN LAUNCHER 1.0.1 package, updater and release workflow smoke test."""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app_pojavlauncher"
JAVA = APP / "src/main/java/net/kdt/pojavlaunch"
version = (ROOT / "version.properties").read_text()
gradle = (APP / "build.gradle").read_text()
policy = (JAVA / "aerix/bridge/LauncherUpdatePolicy.kt").read_text()
updater = (JAVA / "aerix/bridge/LauncherUpdater.kt").read_text()
workflow = (ROOT / ".github/workflows/release.yml").read_text()
errors = []
def check(ok, message):
    if not ok: errors.append(message)

check(__import__("re").search(r"^versionName=\\d+\\.\\d+\\.\\d+$", version, __import__("re").M) is not None, "version.properties must contain a semantic version")
check('applicationId "file.fnlaunchr.top"' in gradle, "release applicationId must be file.fnlaunchr.top")
check("applicationIdSuffix '.debug'" in gradle, "debug must be a separate app ID")
check("versionCode AERIX_VERSION_CODE" in gradle, "versionCode must derive from version.properties")
check("FN-LAUNCHER-$plain" in policy and "FN-LAUNCHER-$VERSION" in workflow,
      "release file names must match updater asset names")
check("/rtxfahim/FN-Launcher/releases/download/" in policy, "updater must trust FN LAUNCHER release assets")
check("api.github.com/repos/rtxfahim/FN-Launcher/releases/latest" in updater,
      "updater must read the FN LAUNCHER repository")
check("file.fnlaunchr.top" in updater, "updater must validate the new package ID")
check("# RELEASE_MARK=1.0.1" in workflow, "release marker must be 1.0.1")
check('"fahimnodes-branding"' in workflow, "release workflow must trigger on the current branch")
check("assembleFullRelease" in workflow and "assembleNoruntimeRelease" in workflow,
      "release workflow must create full-runtime and no-runtime editions")
check("app-release-full" in workflow and "FN-LAUNCHER-*.apk" in workflow,
      "full release APKs must be uploaded as artifacts")
check((ROOT / "docs/releases/v1.0.1.md").is_file(), "v1.0.1 release notes must exist")
if errors:
    print("FN LAUNCHER 1.0.1 smoke test: FAILED")
    for error in errors: print(" -", error)
    sys.exit(1)
print("FN LAUNCHER 1.0.1: identity, updater and release workflow aligned")
