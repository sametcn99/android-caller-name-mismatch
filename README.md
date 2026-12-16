# When Android shows the wrong caller name

**A field guide to Google Phone, WhatsApp and contact aggregation on a Redmi Note 14 Pro+ 5G.**

Contacts and Messages showed the expected name. Google Phone showed an old one, even during fresh calls in both directions. Opening the person from the call history led to a different card from the one found by searching Contacts. That difference made the problem reproducible.

| What changed on the reference phone | Before | After |
|---|---:|---:|
| Numbers with conflicting names in the measured set | 19 | 0 |
| Numbers associated with multiple cards | 20 | 1 |
| Explicit Google–WhatsApp links created during the investigation | 0 | 19 |

One number still had two cards with the **same** lookup title. We left it alone. The first repair passed a live incoming and outgoing call test. The remaining 18 passed provider checks. The [case record](docs/case.md) explains the measurements and their limits.

## Start with the symptom

1. Compare the card opened from a **new** call with the card opened from Contacts. Check the account labels on both cards privately.
2. If both point to the same card, investigate the dialer, calling account or a separate caller ID overlay before considering this repair.
3. If the cards differ, check which titles the Android phone lookup returns. A shared number alone cannot establish that two records represent one person.
4. Only consider linking after confirming the identity, making a backup and reviewing the current grouping.

```mermaid
flowchart LR
  Q["One dialed number"] --> A["Card A · preferred name"]
  Q --> B["Card B · alternate name"]
  A --> G["Google raw contact"]
  A --> T["Telegram raw contact"]
  B --> W["WhatsApp raw contact"]
  G -. "Explicit link between raw IDs" .-> W
```

After the link, the provider returned one card with the Google title for all three tested number formats. The original source rows remained available.

## Try it offline

From the repository root, run these commands with Python 3.10 or newer. They require no phone, credentials or third-party libraries.

```sh
python3 -B tools/demo.py
python3 -B -m unittest discover -s tests -v
```

```text
Before       2 card(s), 2 title(s) -> review
After        1 card(s), 1 title(s) -> already grouped
Leave alone  2 card(s), 1 title(s) -> no conflicting title
```

## Reading paths

| Goal | Start here |
|---|---|
| Understand the evidence, exact build and failed attempts | [Device and case timeline](docs/case.md) |
| Diagnose a similar phone without changing contacts | [Read-only walkthrough](docs/diagnosis.md) |
| Understand Android's data model and the matching algorithm | [Provider internals](docs/provider.md) |
| Build a local APK, review one pair and verify or undo a link | [Repair lab](docs/repair.md) |
| Investigate a failed check or a recurrence | [Troubleshooting](docs/troubleshooting.md) |
| Keep private files out of Git and clean up | [Privacy and retention](docs/privacy.md) |

## What's in the repository

- [Android source](android/Probe.java) and a [local build script](android/build.sh). The default APK requests only contact read access. An explicitly selected repair build supports a single reviewed pair per command.
- [Snapshot validator](tools/review.py) for offline integrity and consistency checks.
- [Synthetic model](tools/demo.py) and [regression tests](tests/test_study.py). These illustrate decisions without reproducing the proprietary dialer.

The Android example adapts the field tool for distribution. The original used a pilot followed by two batches. This edition separates permissions, changes the package IDs and requires an explicit pair index for each write. Both variants were compiled and signature-checked. The revised APKs have not been exercised on a physical phone. Use a disposable test profile first.

**Privacy boundary.** No address book, actual phone numbers, account names, contact identifiers, call log exports, device serials, signing keys or APKs are included. A snapshot created by the repair build contains sensitive personal data. Keep it outside the checkout.
