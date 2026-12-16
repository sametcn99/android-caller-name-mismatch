"""Check a local snapshot without printing its contents or accessing a device."""
import argparse
import hashlib
import hmac
import json
import re
from pathlib import Path


def require(condition):
    if not condition:
        raise ValueError("Snapshot validation failed")


def inspect_snapshot(data, digest):
    require(hmac.compare_digest(hashlib.sha256(data).hexdigest(), digest))
    doc = json.loads(data)
    for field in ("raw", "rules", "data", "plan"):
        require(isinstance(doc[field], list))
    raw = {row["_id"]: row for row in doc["raw"]}
    require(len(raw) == len(doc["raw"]))
    used = set()
    for pair in doc["plan"]:
        number = pair["number"]
        require(re.fullmatch(r"\+[1-9][0-9]{6,14}", number))
        ids = set()
        for side, source in (("wa", "com.whatsapp"), ("google", "com.google")):
            row = pair[side]
            rid = row["_id"]
            require(row == raw[rid] and row["account_type"] == source)
            require(row["deleted"] == "0" and rid not in used)
            require(any(d["raw_contact_id"] == rid and
                        d["mimetype"] == "vnd.android.cursor.item/phone_v2"
                        for d in doc["data"]))
            ids.add(rid)
            used.add(rid)
        require(pair["wa"]["contact_id"] != pair["google"]["contact_id"])
        require(bool(pair["google"]["display_name"]))
        cards = {raw[r]["contact_id"] for r in ids}
        members = {m["_id"] for m in pair["members"]}
        require(members == {r for r in raw if raw[r]["contact_id"] in cards})
        for rule in doc["rules"]:
            require(ids.isdisjoint({rule["raw_contact_id1"], rule["raw_contact_id2"]}))
    return len(raw), len(doc["data"]), len(doc["plan"])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("snapshot", type=Path)
    parser.add_argument("digest", help="SHA-256 displayed by the phone")
    args = parser.parse_args()
    try:
        counts = inspect_snapshot(args.snapshot.read_bytes(), args.digest)
    except (ValueError, KeyError, TypeError, OSError, AttributeError):
        parser.exit(1, "STOP. Check the snapshot, its structure and its digest locally.\n")
    print("Raw rows: %d | Data rows: %d | Pairs needing human review: %d" % counts)


if __name__ == "__main__":
    main()
