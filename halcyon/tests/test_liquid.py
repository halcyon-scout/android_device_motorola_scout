#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Exercise the archived Liquid sources without installing vendor or kernel binaries."""
from pathlib import Path
import shutil
import subprocess as sp
import tempfile
import unittest
import xml.etree.ElementTree as ET

TESTS = Path(__file__).resolve().parent
PORT = TESTS.parent
DEVICE = PORT.parent
PATCHES = PORT / "patches"


class Liquid(unittest.TestCase):
    def test_policy(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            sp.run(["git", "apply", "--include=liquid/LiquidPolicy.java",
                    PATCHES / "vendor_halcyon.patch"], cwd=root, check=True)
            compiler = ["javac"] if shutil.which("javac") else [
                "java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]
            sp.run([*compiler, "-d", root, root / "liquid/LiquidPolicy.java",
                    TESTS / "LiquidPolicyTest.java"], check=True)
            sp.run(["java", "-ea", "-cp", root, "org.halcyon.liquid.LiquidPolicyTest"], check=True)

    def test_scope(self):
        name = "halcyon-scout-liquid-src"
        self.assertIn(name, (DEVICE / "extras/Android.bp").read_text())
        ui = (DEVICE / "extras/LiquidSettings.java").read_text()
        for repo, parts in {
            "frameworks_base": ("QS", "NOTIFICATION", "VOLUME", "CLOCK", "POWER", "CUTOUT"),
            "packages_apps_Nest": ("LAUNCHER",),
            "packages_apps_Settings": ("SETTINGS",),
        }.items():
            patch = (PATCHES / (repo + ".patch")).read_text()
            self.assertIn('":' + name + '"', patch)
            for part in parts:
                self.assertIn("LiquidPolicy." + part, patch)
                self.assertIn(part, ui)
        vendor = (PATCHES / "vendor_halcyon.patch").read_text()
        self.assertIn('name: "' + name + '"', vendor)
        self.assertIn(ET.parse(PORT / "scout-liquid.xml").find("feature").get("name"), vendor)
        for forbidden in ("MediaProjection", "PixelCopy", "getWallpaperFile", "captureDisplay"):
            self.assertNotIn(forbidden, vendor)

    def test_profile_pair(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            d = root / "device/motorola/scout"
            d.mkdir(parents=True)
            shutil.copy(DEVICE / "modules.load.vendor_ramdisk", d)
            kernel = root / "device/motorola/scout-kernel"
            vendor = root / "vendor/motorola/scout"
            kernel.mkdir()
            vendor.mkdir(parents=True)
            (kernel / "kernel").touch()
            shutil.copy(PORT / "liquid.mk", d)
            make = ("TARGET_COPY_OUT_SYSTEM_EXT := system_ext\n"
                    "include device/motorola/scout/liquid.mk\nall:\n\t@echo '$(PRODUCT_COPY_FILES)'\n")

            def enabled():
                return "system_ext/etc/permissions/scout-liquid.xml" in sp.check_output(
                    ["make", "-sf", "-"], input=make, text=True, cwd=root)

            self.assertFalse(enabled())
            (kernel / "scout-liquid-kernel.mk").write_text(
                "scout_liquid_kernel_profile := mt6878-nt37706-vtdr6126a\n")
            self.assertFalse(enabled())
            v = vendor / "scout-liquid-vendor.mk"
            v.write_text("scout_liquid_vendor_profile := other\n")
            self.assertFalse(enabled())
            v.write_text("scout_liquid_vendor_profile := mt6878-mali\n")
            self.assertTrue(enabled())
            (kernel / "kernel").unlink()
            self.assertFalse(enabled())


if __name__ == "__main__":
    unittest.main(verbosity=2)
