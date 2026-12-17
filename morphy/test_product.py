# SPDX-License-Identifier: Apache-2.0
"""Check package selection with GNU make, independent of the Android tree."""
from pathlib import Path
import subprocess
import tempfile
import unittest


class ProductTest(unittest.TestCase):
    def evaluate(self, *, flag=None, variant="userdebug", host=False, renderer=True, fixture=False, taku=False, pair=None):
        with tempfile.TemporaryDirectory() as tmp:
            for folder, present in (("host", host), ("renderer", renderer), ("fixture", fixture)):
                if present:
                    bp = Path(tmp, "packages/apps/MorphyHost", folder, "Android.bp")
                    bp.parent.mkdir(parents=True)
                    bp.touch()
            if pair is not None:
                directory = Path(tmp, "packages/apps/MorphyHost/pair")
                directory.mkdir(parents=True)
                for file in ["Android.bp", *pair]:
                    (directory / file).touch()
            rule = Path(__file__).with_name("product.mk").resolve()
            args = ["make", "-sf", "-", "TARGET_BUILD_VARIANT=" + variant,
                    "SCOUT_TAKU=" + str(taku).lower()]
            if flag is not None:
                args.append("SCOUT_MORPHY=" + flag)
            return subprocess.run(args, cwd=tmp, text=True, capture_output=True,
                input=f"include {rule}\nall:\n\t@echo '$(PRODUCT_PACKAGES)|$(PRODUCT_PACKAGES_DEBUG)'\n")

    def test_default_off(self):
        for variant in ("user", "userdebug", "eng"):
            for flag in (None, "false"):
                for present in (False, True):
                    r = self.evaluate(flag=flag, variant=variant, host=present, fixture=present)
                    self.assertEqual((r.returncode, r.stdout.strip()), (0, "|"))

    def test_pilot(self):
        for variant in ("userdebug", "eng"):
            for fixture in (False, True):
                r = self.evaluate(flag="true", variant=variant, host=True, fixture=fixture)
                self.assertEqual(r.returncode, 0, r.stderr)
                self.assertEqual(r.stdout.strip(), "MorphyHost|" + ("MorphyDisplayFixture" if fixture else ""))

    def test_pair(self):
        result = self.evaluate(flag="true", host=True, pair=["Morphy.apk", "MorphyHost.apk"])
        self.assertEqual(result.stdout.strip(), "MorphyPilotClient MorphyPilotHost|")
        self.assertIn("Incomplete", self.evaluate(flag="true", host=True, pair=["Morphy.apk"]).stderr)
        self.assertIn("userdebug", self.evaluate(flag="true", variant="user", host=True, pair=[]).stderr)

    def test_refuses_invalid_products(self):
        for opts, error in [({}, "Missing"), (dict(host=True, renderer=False), "renderer"), (dict(host=True, variant="user"), "userdebug"),
                            (dict(host=True, taku=True), "regular Scout")]:
            r = self.evaluate(flag="true", **opts)
            self.assertNotEqual(r.returncode, 0)
            self.assertIn(error, r.stderr)
        self.assertIn("true or false", self.evaluate(flag="yes").stderr)


if __name__ == "__main__":
    unittest.main()
