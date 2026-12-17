"""Verifier policy tests using fixed aapt metadata, not real binaries."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "scripts" / "verify-debug-apk.sh"
METADATA = """package: name='com.ducvuathuduc.picofocusroom' versionCode='1'
sdkVersion:'34'
targetSdkVersion:'35'
native-code: 'arm64-v8a'
"""


class ApkPackagingPolicyTest(unittest.TestCase):
    def verify(self, metadata):
        with tempfile.TemporaryDirectory() as directory:
            tools = Path(directory)
            apk = tools / "fixture.apk"
            apk.touch()
            for name, body in {
                "aapt": "printf '%s' \"$FIXTURE_BADGING\"\n",
                "apksigner": "exit 0\n",
                "zipalign": "exit 0\n",
            }.items():
                executable = tools / name
                executable.write_text("#!/bin/sh\n" + body)
                executable.chmod(0o700)
            return subprocess.run(
                ["bash", str(SCRIPT), str(apk)], capture_output=True, text=True,
                env={**os.environ, "ANDROID_BUILD_TOOLS": directory, "FIXTURE_BADGING": metadata},
                check=False,
            )

    def test_accepts_configured_package_with_arm64(self):
        result = self.verify(METADATA)
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_accepts_arm64_after_another_abi(self):
        result = self.verify(METADATA.replace("'arm64-v8a'", "'x86_64' 'arm64-v8a'"))
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_rejects_packaging_without_arm64(self):
        result = self.verify(METADATA.replace("'arm64-v8a'", "'x86_64'"))
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertIn("arm64-v8a", result.stderr)

    def test_rejects_sdk_values_only_embedded_in_other_metadata(self):
        result = self.verify(METADATA.replace("sdkVersion:'34'", "unexpected: sdkVersion:'34'"))
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertIn("expected sdkVersion:", result.stderr)
