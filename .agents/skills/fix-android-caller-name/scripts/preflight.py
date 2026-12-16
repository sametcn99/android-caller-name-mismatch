"""Check host prerequisites. USB access is opt-in and never prints device IDs."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess


def usb_ready(adb, run=subprocess.run):
    try:
        result = run([adb, "-d", "get-state"], capture_output=True, timeout=10)
    except (OSError, subprocess.TimeoutExpired):
        return False
    return result.returncode == 0 and result.stdout.strip() == b"device"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--usb", action="store_true", help="Check one authorized USB target")
    args = parser.parse_args()
    missing = []
    for path in ("README.md", "android/build.sh", "android/AndroidManifest.xml",
                 "android/Probe.java", "tools/review.py"):
        if not Path(path).is_file():
            missing.append(path)
    for command in ("bash", "java", "javac", "keytool", "openssl", "zip", "sed"):
        if not shutil.which(command):
            missing.append(command)
    home = os.environ.get("ANDROID_HOME")
    adb = shutil.which("adb")
    if home:
        sdk = Path(home)
        bundled = sdk / "platform-tools/adb"
        if not adb and bundled.is_file() and os.access(bundled, os.X_OK):
            adb = str(bundled)
            print("Add ANDROID_HOME/platform-tools to PATH before following the README.")
        platform = os.environ.get("PLATFORM", "android-37.2")
        if not (sdk / "platforms" / platform / "android.jar").is_file():
            missing.append("SDK platform")
        tools = sdk / "build-tools" / os.environ.get("BUILD_TOOLS", "36.0.0")
        for name in ("aapt2", "d8", "zipalign", "apksigner"):
            if not (tools / name).is_file() or not os.access(tools / name, os.X_OK):
                missing.append(name)
    else:
        missing.append("ANDROID_HOME")
    if not adb:
        missing.append("adb")
    if missing:
        print("Missing prerequisites: " + ", ".join(missing))
    else:
        print("Host files found. Check JDK and SDK versions before building.")
    if not args.usb:
        print("USB not queried.")
    elif not adb or not usb_ready(adb):
        print("USB check failed. Confirm one authorized device before proceeding.")
        return 2
    else:
        print("ADB reports an authorized USB device. Confirm the intended target.")
    return int(bool(missing))


if __name__ == "__main__":
    raise SystemExit(main())
