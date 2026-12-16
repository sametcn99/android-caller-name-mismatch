"""Small distribution checks. Always perform a manual review as well."""
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


class Distribution(unittest.TestCase):
    def test_relative_links(self):
        for page in [ROOT / "README.md", *ROOT.glob("docs/*.md")]:
            for url in re.findall(r"\]\(([^)]+)\)", page.read_text()):
                if not url.startswith("https://"):
                    self.assertTrue((page.parent / url).is_file(), f"{page.name}: {url}")

    def test_default_manifest_is_read_only(self):
        manifest = ET.parse(ROOT / "android/AndroidManifest.xml")
        key = "{http://schemas.android.com/apk/res/android}name"
        permissions = [entry.get(key) for entry in manifest.findall("uses-permission")]
        self.assertEqual(permissions, ["android.permission.READ_CONTACTS"])
        self.assertIsNone(manifest.find("application/provider"))

    def test_no_device_identifiers_in_docs(self):
        for page in [ROOT / "README.md", *ROOT.glob("docs/*.md")]:
            text = page.read_text()
            self.assertNotRegex(text, r"(?<!\d)(?:\+90|0090|0)?5(?:[ -]?\d){9}(?!\d)")
            self.assertNotRegex(text, r"[\w.-]+@[\w.-]+\.[a-z]+")
            self.assertNotRegex(text, r"/home/[^/]+/|[a-f0-9]{64}")
