#!/usr/bin/env python3
"""Checks that FN LAUNCHER Nightly remains a separate, installable testing channel."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app_pojavlauncher"
GRADLE = (APP / "build.gradle").read_text()
WORKFLOW = (ROOT / ".github/workflows/fn-launcher-nightly.yml").read_text()
DOCS = (ROOT / "docs/BUILD_AND_RELEASE.md").read_text()


class NightlyChannelSmoke(unittest.TestCase):
    def test_nightly_build_type_keeps_debug_identity(self):
        nightly = GRADLE.split("nightly {", 1)[1].split("\n        }", 1)[0]
        self.assertIn("initWith debug", nightly)
        self.assertIn("signingConfig signingConfigs.customDebug", nightly)
        self.assertIn('matchingFallbacks += List.of("debug")', nightly)
        self.assertIn('resValue "string", "app_name", "FN LAUNCHER (Nightly)"', nightly)
        self.assertIn('resValue "string", "aerix_app_label", "FN LAUNCHER (Nightly)"', nightly)
        self.assertNotIn("applicationIdSuffix", nightly)
        self.assertIn('onVariants(selector().withBuildType("nightly"))', GRADLE)
        self.assertIn("output.versionCode.set(AERIX_DEBUG_VERSION_CODE)", GRADLE)

    def test_ci_builds_and_publishes_only_nightly(self):
        self.assertIn(":app_pojavlauncher:assembleNoruntimeNightly", WORKFLOW)
        self.assertIn("APK_NAME: FN-LAUNCHER-Nightly.apk", WORKFLOW)
        self.assertIn("apk/noruntime/nightly/app_pojavlauncher-noruntime-nightly.apk", WORKFLOW)
        self.assertNotIn("assembleNoruntimeDebug", WORKFLOW)
        self.assertIn('TAG="debug-latest"', WORKFLOW)
        self.assertIn('INFO_NAME="NIGHTLY_BUILD.txt"', WORKFLOW)
        self.assertIn("package: file.fnlaunchr.top.debug", WORKFLOW)
        self.assertIn('--title "FN LAUNCHER Nightly (latest)"', WORKFLOW)

    def test_docs_advertise_the_nightly_download_and_current_signing_secrets(self):
        self.assertIn("FN-LAUNCHER-Nightly.apk", DOCS)
        self.assertIn("noruntimeNightly", DOCS)
        self.assertIn("FN_LAUNCHER_KEYSTORE_P12", DOCS)
        self.assertIn("FN_LAUNCHER_KEYSTORE_PASSWORD", DOCS)
        self.assertIn("FN_LAUNCHER_KEYSTORE_ALIAS", DOCS)
        self.assertNotIn("AERIX_KEYSTORE_P12", DOCS)


if __name__ == "__main__":
    unittest.main()
