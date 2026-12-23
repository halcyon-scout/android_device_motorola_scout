#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Offline checks for the Scout Extras branch. Uses the exact archived SystemUI code."""
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET

HERE = Path(__file__).resolve().parent
DEVICE = HERE.parents[1]
APP = DEVICE / "extras"
PATCH = DEVICE / "halcyon/patches/frameworks_base.patch"
UI = Path("packages/SystemUI/src/com/android/systemui/statusbar")


class Extras(unittest.TestCase):
    def test_package_and_permissions(self):
        manifest = ET.parse(APP / "AndroidManifest.xml")
        name = "{http://schemas.android.com/apk/res/android}name"
        permissions = {p.attrib[name] for p in manifest.findall("uses-permission")}
        self.assertEqual(permissions, {"android.permission." + s for s in (
            "WRITE_SECURE_SETTINGS", "MANAGE_GAME_MODE", "ACCESS_NOTIFICATION_POLICY",
            "GET_APP_OPS_STATS")})
        self.assertIn("PRODUCT_PACKAGES += ScoutExtras", (DEVICE / "halcyon_scout.mk").read_text())
        self.assertIn('name: "ScoutExtras"', (APP / "Android.bp").read_text())
        self.assertEqual(manifest.find("application/activity").attrib[name], ".ScoutActivity")
        self.assertFalse(manifest.findall("application/service"))
        self.assertEqual(manifest.find("application").get(
            "{http://schemas.android.com/apk/res/android}allowBackup"), "false")
        for file in APP.rglob("*.xml"):
            ET.parse(file)

    def test_shared_settings(self):
        app = (APP / "ScoutActivity.java").read_text()
        patch = PATCH.read_text()
        self.assertIn('PREFIX = "scout_extras_"', app)
        self.assertIn('PREFIX = "scout_extras_"', patch)
        for key in ("alerts", "wave", "music", "weather", "zone", "clock"):
            self.assertIn('"' + key + '"', app)
            self.assertIn('"' + key + '"', patch)
        self.assertIn('!"scout".equals(Build.DEVICE)', patch)
        for name in ("attach", "state", "tick", "posted", "removed"):
            self.assertIn("ScoutSurfaces." + name + "(", patch)
        self.assertNotIn("getPrimaryClip(", app)
        self.assertNotIn("setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)",
                         (APP / "GamePanel.java").read_text())

    def test_java(self):
        with tempfile.TemporaryDirectory(prefix="scout-extras-") as folder:
            root = Path(folder)
            subprocess.run(["git", "apply", "--include=" + str(UI / "ScoutPolicy.java"), PATCH],
                           cwd=root, check=True)
            compiler = ["javac"] if shutil.which("javac") else [
                "java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]
            subprocess.run([*compiler, "-proc:none", "-encoding", "UTF-8", "-d", root,
                            root / UI / "ScoutPolicy.java", APP / "ScoutModel.java",
                            HERE / "ExtrasModelTest.java", HERE / "ExtrasPolicyTest.java"], check=True)
            for name in ("org.halcyon.scout.extras.ExtrasModelTest",
                         "com.android.systemui.statusbar.ExtrasPolicyTest"):
                subprocess.run(["java", "-ea", "-cp", root, name], check=True)


if __name__ == "__main__":
    unittest.main(verbosity=2)
