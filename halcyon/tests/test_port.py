#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Run with python3 halcyon/tests/test_port.py from the device checkout."""
import json
import os
from pathlib import Path
import re
import subprocess as sp
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from unittest.mock import patch

TESTS = Path(__file__).resolve().parent
sys.path.insert(0, str(TESTS.parent))
import prepare  # noqa: E402

DEVICE = prepare.DEVICE
HERE = prepare.HERE


class PublicPort(unittest.TestCase):
    def test_project_and_patches(self):
        pins, patches = prepare.public_projects()
        self.assertEqual(len(patches), 12)
        for dep in json.loads((DEVICE / "halcyon.dependencies").read_text()):
            self.assertIn(dep["target_path"], pins)
            self.assertIn('name="' + dep["repository"] + '"', (HERE / "scout.xml").read_text())
        for path, change in patches.items():
            body = change.read_text()
            self.assertIn(pins[path], body)
            self.assertIn("diff --git ", body)
            out = sp.check_output(["git", "apply", "--numstat", change], cwd=DEVICE, text=True)
            self.assertTrue(out.strip(), path)
            self.assertNotIn(".rej", out)
        self.assertFalse(any(p.startswith(("vendor/motorola/", "device/motorola/")) for p in pins))

    def test_fork_manifest(self):
        pins, patches = prepare.public_projects()
        forks = prepare.published_forks()
        liquid = {"frameworks/base", "packages/apps/Nest", "packages/apps/Settings", "vendor/halcyon"}
        self.assertEqual(set(forks), liquid | {"frameworks/av", "hardware/mediatek"})
        xml = ET.parse(HERE / "scout_forks.xml")
        self.assertEqual(xml.find("remote").attrib, {
            "name": "scout-platform", "fetch": "https://github.com/halcyon-scout/"})
        self.assertEqual(len(xml.findall("extend-project")), len(forks))
        for node in xml.findall("extend-project"):
            path = node.attrib["path"]
            self.assertIn(path, patches)
            self.assertEqual(node.attrib["name"], path.replace("/", "_"))
            self.assertEqual(node.attrib["remote"], "scout-platform")
            branch = "scout-extras-17.0" if path in liquid else "halcyon-17.0"
            self.assertEqual(node.attrib["upstream"], f"refs/heads/{branch}")
            base, head = forks[path]
            self.assertEqual(base, pins[path])
            self.assertRegex(head, r"^[a-f0-9]{40}$")
            self.assertNotEqual(head, base)

    def test_published_fork(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            path = "frameworks/base"
            repo = root / path
            repo.mkdir(parents=True)
            prepare.git(repo, "init", "-q")

            def commit(text):
                (repo / "sample").write_text(text)
                prepare.git(repo, "add", "sample")
                prepare.git(repo, "-c", "user.name=Test", "-c", "user.email=test@localhost",
                            "commit", "-qm", "fixture")
                return prepare.clean_head(repo)

            base = commit("before\n")
            commit("intermediate\n")
            head = commit("after\n")
            change = root / "test.patch"
            change.write_text(prepare.git(repo, "diff", base, head) + "\n")
            projects = ({path: base}, {path: change})
            with patch.object(prepare, "public_projects", return_value=projects), \
                    patch.object(prepare, "published_forks", return_value={path: (base, head)}):
                prepare.prepare(root, apply=True)
                prepare.prepare(root)
                self.assertEqual(prepare.clean_head(repo), head)
                original = change.read_text()
                change.write_text(original.replace("+after", "+wrong"))
                with self.assertRaisesRegex(ValueError, "git apply"):
                    prepare.prepare(root, apply=True)
                change.write_text(original)
                self.assertEqual(prepare.clean_head(repo), head)
                commit("another revision\n")
                with self.assertRaisesRegex(ValueError, "expected"):
                    prepare.prepare(root, apply=True)

    def test_product_and_policy(self):
        for file in DEVICE.rglob("*.xml"):
            if not file.is_relative_to(DEVICE / "prebuilts"):
                ET.parse(file)
        self.assertIn("$(LOCAL_DIR)/halcyon_scout.mk", (DEVICE / "AndroidProducts.mk").read_text())
        source = "\n".join((DEVICE / p).read_text() for p in
                           ("AndroidProducts.mk", "halcyon_scout.mk", "BoardConfig.mk", "device.mk"))
        for legacy in ("vendor/lineage/", "lineage-sdk/", "lineage_scout", "vendor/gapps/",
                       "lineage.updater.uri", "SPOOF_FIRST_API_LEVEL_32"):
            self.assertNotIn(legacy, source)
        for current in ("PRODUCT_NAME := halcyon_scout", "vendor/halcyon/config/common.mk",
                        "vendor/halcyon/config/BoardConfigReservedSize.mk",
                        "PRODUCT_SHIPPING_API_LEVEL := 35", "TARGET_BOARD_API_LEVEL := 34",
                        "vendor/motorola/scout/scout-vendor.mk", "BOARD_AVB_ENABLE := true"):
            self.assertIn(current, source)
        base = (HERE / "patches/frameworks_base.patch").read_text()
        self.assertIn("ServiceManager.checkService(IAntiFlicker.DESCRIPTOR", base)
        self.assertIn("Settings.System.CHARGING_CONTROL_LIMIT", base)
        self.assertNotIn("LineageSettings.", base)
        self.assertIn("config_udfpsMotoPanelMode", base)
        self.assertIn("config_show_advanced_refresh_rate",
                      (DEVICE / "overlay/SettingsResScout/res/values/config.xml").read_text())

    def test_firmware_list(self):
        entries = [x.strip() for x in (DEVICE / "proprietary-firmware.txt").read_text().splitlines()
                   if x.strip() and not x.startswith("#")]
        self.assertEqual(len(entries), 18)
        for line in entries:
            self.assertRegex(line, r"^[\w.-]+\.img;AB\|[0-9a-f]{40}$")
            self.assertNotRegex(line, r"^(preloader|efuse)")
        for path in DEVICE.glob("modules.load.*"):
            modules = path.read_text().split()
            self.assertTrue(modules)
            self.assertTrue(all(re.fullmatch(r"[\w.+-]+\.ko", name) for name in modules))

    def test_missing_and_lfs_inputs(self):
        with tempfile.TemporaryDirectory() as temp:
            image = Path(temp) / "boot.img"
            with self.assertRaisesRegex(ValueError, "missing"):
                prepare.materialized(image)
            image.write_text("version https://git-lfs.github.com/spec/v1\n")
            with self.assertRaisesRegex(ValueError, "LFS pointer"):
                prepare.materialized(image)
            with patch.dict(os.environ, SCOUT_SCOUTDROP="no"):
                with self.assertRaises(ValueError):
                    prepare.enabled("SCOUT_SCOUTDROP")

    def test_charging_hal(self):
        # Extract the exact new header, then compile the host test against it.
        with tempfile.TemporaryDirectory() as temp:
            change = HERE / "patches/hardware_lineage_interfaces.patch"
            sp.run(["git", "apply", "--include=health/aidl/default/MotorolaLimits.h", change],
                   cwd=temp, check=True)
            binary = Path(temp) / "limits"
            sp.run(["c++", "-std=c++17", "-Wall", "-Wextra", "-Werror", "-Ihealth/aidl/default",
                    TESTS / "limits.cpp", "-o", binary], cwd=temp, check=True)
            sp.run([binary], check=True)

    def test_all_or_nothing_preflight(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            pins, patches = {}, {}
            for path in ("frameworks/base", "frameworks/av"):
                repo = root / path
                repo.mkdir(parents=True)
                prepare.git(repo, "init", "-q")
                (repo / "sample").write_text("before\n")
                prepare.git(repo, "add", "sample")
                prepare.git(repo, "-c", "user.name=Test", "-c", "user.email=test@localhost",
                            "commit", "-qm", "baseline")
                pins[path] = prepare.clean_head(repo)
                patches[path] = root / (repo.name + ".patch")
                patches[path].write_text("--- a/sample\n+++ b/sample\n@@ -1 +1 @@\n-before\n+after\n")
            with patch.object(prepare, "public_projects", return_value=(pins, patches)):
                with self.assertRaisesRegex(ValueError, "Pending"):
                    prepare.prepare(root)
                sample = root / "frameworks/av/sample"
                sample.write_text("local\n")
                with self.assertRaisesRegex(ValueError, "local edits"):
                    prepare.prepare(root, apply=True)
                self.assertEqual((root / "frameworks/base/sample").read_text(), "before\n")
                self.assertEqual(sample.read_text(), "local\n")
                sample.write_text("before\n")
                prepare.prepare(root, apply=True)
                before = [prepare.clean_head(root / p) for p in pins]
                prepare.prepare(root, apply=True)
                self.assertEqual(before, [prepare.clean_head(root / p) for p in pins])
                self.assertEqual(sample.read_text(), "after\n")


if __name__ == "__main__":
    unittest.main(verbosity=2)
