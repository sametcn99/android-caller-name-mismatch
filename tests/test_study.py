import hashlib
import json
import unittest

from tools.demo import classify
from tools.review import inspect_snapshot


class Decisions(unittest.TestCase):
    def test_repeated_lookup_rows(self):
        self.assertEqual(classify("ABAB", "XYXY", ["Google", "WhatsApp"]), "review")

    def test_same_label(self):
        self.assertEqual(classify("AB", "XX", ["Google", "WhatsApp"]), "no conflicting title")

    def test_same_card(self):
        self.assertEqual(classify("AA", "XX", ["Google", "WhatsApp"]), "already grouped")

    def test_ambiguous(self):
        for extra in ("SIM", "Google", "WhatsApp"):
            self.assertEqual(classify("AB", "XY", ["Google", "WhatsApp", extra]), "hold")

    def test_existing_rule(self):
        self.assertEqual(classify("AB", "XY", ["Google", "WhatsApp"], True), "hold")


class Snapshot(unittest.TestCase):
    def setUp(self):
        a = dict(_id="A", contact_id="X", account_type="com.google",
                 display_name="preferred", deleted="0")
        b = dict(_id="B", contact_id="Y", account_type="com.whatsapp", deleted="0")
        # The generated value exists only in memory and never reaches a dialer.
        pair = dict(google=a.copy(), wa=b.copy(), members=[a, b], number="+1" + "0" * 8)
        self.doc = dict(raw=[a, b], rules=[], plan=[pair],
                        data=[dict(raw_contact_id=i, mimetype="vnd.android.cursor.item/phone_v2")
                              for i in ("A", "B")])

    def check(self):
        blob = json.dumps(self.doc).encode()
        return inspect_snapshot(blob, hashlib.sha256(blob).hexdigest())

    def test_complete(self):
        self.assertEqual(self.check(), (2, 2, 1))

    def test_bad_digest(self):
        with self.assertRaises(ValueError):
            inspect_snapshot(b"{}", "wrong")

    def test_reused_row(self):
        self.doc["plan"] *= 2
        with self.assertRaises(ValueError):
            self.check()

    def test_changed_source(self):
        self.doc["raw"][0]["account_type"] = "unexpected"
        with self.assertRaises(ValueError):
            self.check()

    def test_missing_phone(self):
        self.doc["data"].pop()
        with self.assertRaises(ValueError):
            self.check()

    def test_rule_conflict(self):
        self.doc["rules"].append(dict(raw_contact_id1="A", raw_contact_id2="C"))
        with self.assertRaises(ValueError):
            self.check()
