"""Verify FN LAUNCHER package identity, app icon and visible branding."""
from pathlib import Path
import unittest
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app_pojavlauncher"
RES = APP / "src/main/res"
ACTIVE = {"file.fnlaunchr.top", "file.fnlaunchr.top.debug", "file.fnlaunchr.top.pub"}
LEGACY = {"net.al.aerixlauncher", "net.al.aerixlauncher.debug", "net.al.aerixlauncher.pub",
          "net.kdt.pojavlaunch", "net.kdt.pojavlaunch.debug", "net.kdt.pojavlaunch.pub"}

class BrandingIdentitySmoke(unittest.TestCase):
    def test_release_and_testing_application_ids(self):
        gradle = (APP / "build.gradle").read_text()
        self.assertIn('applicationId "file.fnlaunchr.top"', gradle)
        self.assertNotIn('applicationId "net.al.aerixlauncher"', gradle)
        self.assertIn("applicationIdSuffix '.debug'", gradle)
        for package in ACTIVE:
            self.assertIn("'application_package', '" + package + "'", gradle)
        self.assertIn("'storageProviderAuthorities', 'file.fnlaunchr.top.scoped.gamefolder'", gradle)
        self.assertIn("namespace 'net.kdt.pojavlaunch'", gradle)
        version_text = (ROOT / "version.properties").read_text()
        self.assertRegex(version_text, r"(?m)^versionName=\\d+\\.\\d+\\.\\d+$")
        self.assertIn("versionName AERIX_VERSION_NAME", gradle)

    def test_legacy_ids_are_discoverable_only_for_migration(self):
        manifest = ET.parse(APP / "src/main/AndroidManifest.xml").getroot()
        ns = "{http://schemas.android.com/apk/res/android}"
        queried = {p.get(ns + "name") for p in manifest.findall("./queries/package")}
        self.assertTrue(LEGACY <= queried)
        activity = (APP / "src/main/java/net/kdt/pojavlaunch/LauncherActivity.java").read_text()
        self.assertIn("getLaunchIntentForPackage(packageName)", activity)
        self.assertIn("R.string.migration_notice", activity)

    def test_app_logo_3_is_the_android_icon(self):
        source = ROOT / "App-logo-3.jpg"
        for target in (RES / "drawable-nodpi/app_logo.jpg", RES / "mipmap-nodpi/app_logo.jpg"):
            self.assertEqual(target.read_bytes(), source.read_bytes(), str(target))
        manifest = (APP / "src/main/AndroidManifest.xml").read_text()
        self.assertIn('android:icon="@mipmap/app_logo"', manifest)
        self.assertIn('android:roundIcon="@mipmap/app_logo"', manifest)
        self.assertIn("@drawable/app_logo", (RES / "drawable/ic_aerix_adaptive_foreground.xml").read_text())

    def test_default_visible_labels_and_notifications(self):
        root = ET.parse(RES / "values/strings.xml").getroot()
        for key in ("app_short_name", "aerix_app_label", "lazy_service_default_title"):
            self.assertEqual(root.find(f"string[@name='{key}']").text, "FN LAUNCHER")
        credit_root = ET.parse(RES / "values/aerix_strings.xml").getroot()
        credits = credit_root.find("string[@name='aerix_about_credits']").text
        self.assertIn("Zalith Launcher 2", credits)
        self.assertIn("PojavLauncher", credits)
        self.assertIn("RTX FAHIM", credits)
        self.assertIn("DERX SIFAT", credits)
        client = (APP / "src/main/java/net/kdt/pojavlaunch/aerix/client/AerixClientInstaller.kt").read_text()
        self.assertIn('"FN Client $version"', client)
        self.assertIn('"Aerix Client $mcVersion"', client)  # legacy-name migration remains available

    def test_modpack_browser_uses_fn_branding(self):
        browser = (APP / "src/main/java/net/kdt/pojavlaunch/aerix/ui/screens/ModpackBrowserScreen.kt").read_text()
        self.assertIn('text = "FN LAUNCHER"', browser)
        self.assertNotIn('text = "Aerix"', browser)

    def test_quick_tools_removes_aerix_account_branding(self):
        quick = (APP / "src/main/java/net/kdt/pojavlaunch/aerix/ui/screens/QuickToolsScreen.kt").read_text()
        self.assertNotIn('ToolRow("Aerix account"', quick)
        self.assertNotIn("LauncherSection.AERIX_ACCOUNT", quick)
        self.assertIn("your FN profile", quick)
        self.assertNotIn("your Aerix profile", quick)

    def test_about_hides_project_link_but_keeps_third_party_attribution(self):
        about = (APP / "src/main/java/net/kdt/pojavlaunch/aerix/ui/screens/AboutScreen.kt").read_text()
        self.assertNotIn("TARGET_SOURCE_URL", about)
        self.assertNotIn("R.string.aerix_about_source", about)
        self.assertIn("R.string.aerix_about_ui_source", about)
        self.assertIn("R.string.aerix_about_license", about)

    def test_game_window_respects_ignore_notch_preference(self):
        game = (APP / "src/main/java/net/kdt/pojavlaunch/game/GameActivity.java").read_text()
        base = (APP / "src/main/java/net/kdt/pojavlaunch/BaseActivity.java").read_text()
        tools = (APP / "src/main/java/net/kdt/pojavlaunch/Tools.java").read_text()
        self.assertIn("return super.shouldIgnoreNotch();", game)
        self.assertIn("return PREF_IGNORE_NOTCH;", base)
        self.assertIn("LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER", tools)
        self.assertIn("if(!ignoreNotch) insetMask |= WindowInsets.Type.displayCutout();", tools)

if __name__ == "__main__":
    unittest.main()
