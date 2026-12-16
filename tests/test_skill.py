"""Exercise the skill helper without connecting a device or launching real ADB."""
import contextlib
import importlib.util
import io
import subprocess
import unittest
from pathlib import Path
from unittest.mock import Mock, patch

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / ".agents/skills/fix-android-caller-name/scripts/preflight.py"
SPEC = importlib.util.spec_from_file_location("preflight", SCRIPT)
preflight = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(preflight)


class SkillPreflight(unittest.TestCase):
    def test_no_implicit_device_access(self):
        with patch("sys.argv", ["preflight.py"]), patch.object(preflight, "usb_ready") as usb:
            with contextlib.redirect_stdout(io.StringIO()):
                preflight.main()
            usb.assert_not_called()

    def test_one_usb_target(self):
        run = Mock(return_value=subprocess.CompletedProcess([], 0, b"device\n"))
        self.assertTrue(preflight.usb_ready("adb", run))
        run.assert_called_once_with(["adb", "-d", "get-state"], capture_output=True, timeout=10)

    def test_fail_closed(self):
        for code, response in [(0, b"offline"), (0, b"unauthorized"), (1, b"device"), (1, b"")]:
            run = Mock(return_value=subprocess.CompletedProcess([], code, response))
            self.assertFalse(preflight.usb_ready("adb", run))

    def test_timeout_or_missing_binary(self):
        for error in (OSError(), subprocess.TimeoutExpired(["adb"], 10)):
            self.assertFalse(preflight.usb_ready("adb", Mock(side_effect=error)))

    def test_does_not_print_device_errors(self):
        with patch("sys.argv", ["preflight.py", "--usb"]), patch.object(
            preflight.shutil, "which", return_value="adb"
        ), patch.object(preflight, "usb_ready", return_value=False):
            output = io.StringIO()
            with contextlib.redirect_stdout(output):
                self.assertEqual(preflight.main(), 2)
            self.assertIn("USB check failed", output.getvalue())
