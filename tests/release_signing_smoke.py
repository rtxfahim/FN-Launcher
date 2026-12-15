#!/usr/bin/env python3
"""Secure single-signer release checks for the new FN LAUNCHER package."""
from pathlib import Path
import subprocess
import sys
import re

ROOT = Path(__file__).resolve().parents[1]
GRADLE = (ROOT / "app_pojavlauncher/build.gradle").read_text()
WF = (ROOT / ".github/workflows/release.yml").read_text()
tracked = subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, text=True)
errors = []
def check(ok, message):
    if not ok: errors.append(message)

check(tracked.returncode == 0, "git ls-files must be available for the key audit")
tracked_files = tracked.stdout.split() if tracked.returncode == 0 else []
leaks = [p for p in tracked_files if p.endswith((".p12", ".pkcs12")) or p.endswith("aerix_legacy.p12.b64")]
check(not leaks, f"private PKCS12 or retired signer file is tracked: {leaks}")
check("FN_LAUNCHER_KEYSTORE_FILE" in GRADLE and "FN_LAUNCHER_KEYSTORE_PASSWORD" in GRADLE,
      "release signing must read its private key and password from the environment")
check("signingConfig signingConfigs.fnLauncherRelease" in GRADLE,
      "release buildType must use the secret-backed release key")
release_block = GRADLE[GRADLE.index("        release {"):]
release_block = release_block[:release_block.index("\n        }")]
check("customDebug" not in release_block, "release APK must not use the public Android debug key")
check("secrets.FN_LAUNCHER_KEYSTORE_P12" in WF and "RUNNER_TEMP" in WF,
      "workflow must decode the signing key into the runner temp directory")
check("FN_LAUNCHER_KEYSTORE_P12 is not set" in WF, "missing signing secret must fail closed")
check("secrets.FN_LAUNCHER_KEYSTORE_PASSWORD" in WF and "secrets.FN_LAUNCHER_KEYSTORE_ALIAS" in WF,
      "workflow must use FN LAUNCHER password and alias secrets")
check(":-fnlauncher}" in WF, "workflow must default the new FN LAUNCHER key alias")
check("aerix_legacy.p12" not in WF and "AERIX_LEGACY" not in WF,
      "retired public signer must never be used in FN LAUNCHER")
check("LEGACY=true" not in WF and "--next-signer" not in WF,
      "FN LAUNCHER release must be single-signed")
check("Verify release signing on every APK" in WF and "exactly one signer" in WF,
      "workflow must verify exactly one signer on all APKs")
version_text = (ROOT / "version.properties").read_text()
version_match = re.search(r"^versionName=(\d+\.\d+\.\d+)$", version_text, re.MULTILINE)
version_name = version_match.group(1) if version_match else ""
check(bool(version_name) and f"# RELEASE_MARK={version_name}" in WF,
      "release marker must match version.properties")
if errors:
    print("release signing smoke: FAILED")
    for error in errors: print(" -", error)
    sys.exit(1)
print("release signing smoke: secure single-key signing checks passed")
