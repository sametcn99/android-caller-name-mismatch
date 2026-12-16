"""Small distribution checks. Always perform a manual review as well."""
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


class Distribution(unittest.TestCase):
    def test_relative_links(self):
        text = (ROOT / "README.md").read_text()
        headings = re.findall(r"^#{1,3} (.+)$", text, re.M)
        anchors = {re.sub(r"[^a-z0-9 -]", "", title.lower()).replace(" ", "-")
                   for title in headings}
        for url in re.findall(r"\]\(([^)]+)\)", text):
            if url.startswith("#"):
                self.assertIn(url[1:], anchors)
            elif not url.startswith("https://"):
                self.assertTrue((ROOT / url).is_file(), url)

    def test_guide_order(self):
        text = (ROOT / "README.md").read_text()
        self.assertEqual(re.findall(r"^## (\d+)\. ", text, re.M), list("1234567"))
        self.assertEqual(text.count("<details>"), text.count("</details>"))
        self.assertNotIn("](docs/", text)

    def test_default_manifest_is_read_only(self):
        manifest = ET.parse(ROOT / "android/AndroidManifest.xml")
        key = "{http://schemas.android.com/apk/res/android}name"
        permissions = [entry.get(key) for entry in manifest.findall("uses-permission")]
        self.assertEqual(permissions, ["android.permission.READ_CONTACTS"])
        self.assertIsNone(manifest.find("application/provider"))

    def test_no_device_identifiers_in_docs(self):
        text = (ROOT / "README.md").read_text()
        self.assertNotRegex(text, r"(?<!\d)(?:\+90|0090|0)?5(?:[ -]?\d){9}(?!\d)")
        self.assertNotRegex(text, r"[\w.-]+@[\w.-]+\.[a-z]+")
        self.assertNotRegex(text, r"/home/[^/]+/|[a-f0-9]{64}")
