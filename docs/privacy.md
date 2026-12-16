# Handling personal data

[Guide](../README.md) · [Review workflow](repair.md)

## What each operation touches

| Operation | Reads | Persists or changes |
|---|---|---|
| Offline demo and tests | Synthetic objects in memory | No contact files |
| Audit | Phone rows, membership, account metadata, rules and lookup labels | Counts on the screen |
| Backup | Accessible active raw records, Data fields, exceptions and candidate pairs | Private snapshot with personal data |
| Review | Local copy of that snapshot | Counts only on standard output |
| Link or undo | Saved pair and live provider state | A relationship between two raw IDs |
| Check | Snapshot, current rules and current cards | Status on the screen |

Neither APK requests internet, call history, SMS or external storage permissions. A provider change may still trigger other installed sync adapters. The repair build exposes a read-only snapshot through a provider restricted to DUMP-authorized shell UID 2000. Any trusted ADB host with that access can potentially read it. Protect the host, cable and phone. Revoke unneeded debugging trust after use.

Snapshots are plain JSON. Names, addresses, email, account identifiers, images, phone numbers and other fields can appear inside them. A private file mode does not encrypt data. The app keeps its own copy and the operator owns any exported copies. A provider snapshot does not include proprietary app databases, chat histories or every server-side field.

## Before sharing

1. Start from a clean checkout. Keep working data and screenshots outside it.
2. Inspect the staged file list with `git diff --cached --name-only`, then review the staged text locally.
3. Exclude APKs, signing material, contact exports, backup digests, IDs, device serials, logs, UI dumps, call times and actual names or numbers. Even a hash of a phone number may be guessable.
4. Use symbolic labels and aggregate counts. A device model and software build can still narrow the population. Share only with permission.
5. If a private file was committed, stop before publishing. Removing it from the latest tree does not erase Git history.

## Cleanup

Keep a verified private backup until the owner has finished testing. Revoke Contacts access in App info when no longer needed. Uninstalling the lab app removes its private snapshot and access to its in-app undo function. It does not request reversal of the provider links. Remove transferred APK copies and temporary signing material according to your retention policy. Never delete the only recoverable copy of a backup.
