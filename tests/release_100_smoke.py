#!/usr/bin/env python3
"""FN LAUNCHER package, updater and release workflow smoke test."""
from pathlib import Path
import sys
import re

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

version_match = re.search(r"^versionName=(\d+\.\d+\.\d+)$", version, re.MULTILINE)
version_name = version_match.group(1) if version_match else ""
check(bool(version_name), "version.properties must contain a semantic version")
check('applicationId "file.fnlaunchr.top"' in gradle, "release applicationId must be file.fnlaunchr.top")
check("applicationIdSuffix '.debug'" in gradle, "debug must be a separate app ID")
check("versionCode AERIX_VERSION_CODE" in gradle, "versionCode must derive from version.properties")
check("FN-LAUNCHER-$plain" in policy and "FN-LAUNCHER-$VERSION" in workflow,
      "release file names must match updater asset names")
check("/rtxfahim/FN-Launcher/releases/download/" in policy, "updater must trust FN LAUNCHER release assets")
check("api.github.com/repos/rtxfahim/FN-Launcher/releases/latest" in updater,
      "updater must read the FN LAUNCHER repository")
check("file.fnlaunchr.top" in updater, "updater must validate the new package ID")
check(bool(version_name) and f"# RELEASE_MARK={version_name}" in workflow,
      "release marker must match version.properties")
check('"fahimnodes-branding"' in workflow, "release workflow must trigger on the current branch")
check("assembleFullRelease" in workflow and "assembleNoruntimeRelease" in workflow,
      "release workflow must create full-runtime and no-runtime editions")
check("app-release-full" in workflow and "FN-LAUNCHER-*.apk" in workflow,
      "full release APKs must be uploaded as artifacts")
check(bool(version_name) and (ROOT / f"docs/releases/v{version_name}.md").is_file(),
      "release notes for the version in version.properties must exist")
if errors:
    print("FN LAUNCHER release smoke test: FAILED")
    for error in errors: print(" -", error)
    sys.exit(1)
print(f"FN LAUNCHER {version_name}: identity, updater and release workflow aligned")
