# How to fix the wrong caller name in Google Phone

**Contacts and Messages show the right name, but Google Phone shows an old name on incoming and outgoing calls.** This guide walks through a case on a Redmi Note 14 Pro+ 5G running HyperOS 3 and Android 16. The repair required no root access.

**[Use an agent](#use-an-agent)** · [Follow the manual steps](#follow-the-guide) · [See the device results](#device-and-results)

## What went wrong

A second Google account had temporarily synced contacts to the phone. After the account was removed, searching Contacts showed the expected name. Opening the same number from a fresh call in Phone opened a different card labeled WhatsApp. Even the WhatsApp chat itself showed the expected name.

Android had **two separate contact cards for one number**. One card took its name from Google. The other came from WhatsApp and still carried the alternate name. Phone selected that second card. Clearing call history or refreshing WhatsApp contacts left the two cards separate.

## What fixed it

We confirmed both records belonged to the same person, backed up their existing relationships, then asked Android to keep the Google and WhatsApp records together. Android chose the Google name for the combined card. No names or numbers were rewritten.

| On the reference phone | Before | After |
|---|---:|---:|
| Numbers with conflicting caller names | 19 | 0 |
| Numbers on multiple cards | 20 | 1 |
| Google–WhatsApp links created during this investigation | 0 | 19 |

The remaining number already showed the same name on both cards. We left it alone. The first contact passed live calls in both directions. We checked the other 18 through Android's contact provider.

## Use an agent

The repository includes an [Agent Skill](.agents/skills/fix-android-caller-name/SKILL.md) that walks a local coding agent through the same seven steps. You can also follow the guide manually. The skill needs access to the checkout. USB diagnosis additionally requires a computer connected to the owner's phone.

1. Clone the repository as shown in [step 2](#2-connect-the-phone). Open its root in a trusted local agent workspace.
2. If the agent discovers repository skills under `.agents/skills/`, invoke the skill by name. For Codex, start with this prompt.

   ```text
   Use $fix-android-caller-name. Google Phone shows an old name on new
   calls, but Contacts and Messages look right. Start with a read-only
   diagnosis. Ask before installing anything or changing contacts.
   ```

3. If your agent does not discover skills automatically, give it this instruction from the checkout root.

   ```text
   Read .agents/skills/fix-android-caller-name/SKILL.md and follow it
   with this repository's README. Diagnose my Android caller name mismatch.
   Keep my address book local. Stop after the audit and explain the counts.
   ```

4. If the audit finds candidates, ask the agent to guide you through a backup and a private review. Confirm only the index you inspected. A typical follow-up is “Help me verify the backup and review one candidate locally. Wait for my confirmation before linking it.”

**Try the host check without a phone** from the repository root.

```bash
python3 -B .agents/skills/fix-android-caller-name/scripts/preflight.py
```

The helper checks files and tools. Only the optional `--usb` flag runs `adb -d get-state`. Neither mode installs an APK or edits contacts. Exit codes are 0 for the requested checks passing, 1 for missing prerequisites and 2 for a failed USB check. A successful check does not verify the contact owner's identity.

Keep snapshots and backup digests out of prompts. The agent should never need a phone number, screenshot, account email or address book export in chat. If the agent runs only in the cloud, use the [offline tests](#offline-tests) or run the device steps locally.

## Follow the guide

| Stage | What to do |
|---|---|
| Diagnose | [1. Compare the cards](#1-compare-the-cards) · [2. Connect the phone](#2-connect-the-phone) · [3. Run the audit](#3-run-the-audit) |
| Prepare | [4. Back up the contacts](#4-back-up-the-contacts) · [5. Review one pair](#5-review-one-pair) |
| Repair | [6. Link the records](#6-link-the-records) · [7. Test both directions](#7-test-both-directions) |
| Finish | [Undo a link](#undo-a-link) · [Clean up](#clean-up) · [Troubleshooting](#troubleshooting) |
| Reference | [Device and results](#device-and-results) · [How Android matches contacts](#how-android-matches-contacts) · [Offline tests](#offline-tests) |

> [!WARNING]
> Start with a disposable test profile. This example assumes Turkish numbering rules and a preferred Google name. A shared or recycled number can belong to different people. Never link records solely because their digits match.

## 1. Compare the cards

**Start on the phone.** No software installation is required for this step.

1. Search for the person in Google Contacts. Note the account label and displayed name privately.
2. Open the same person's card from a recent call in Google Phone. Compare the complete number, including the country code, and the source account.
3. Check what appears on a fresh call. An existing history entry may still contain an old cached label.

| What you observe | Next check |
|---|---|
| Only old history is wrong | Inspect a fresh call before considering any edits. |
| New calls are wrong in both directions | Compare both cards and inspect lookup results. |
| An overlay shows the wrong label but the native call card is right | Identify the screening and overlay apps. |
| A number belongs to a household, business switchboard or reused SIM | Stop automatic matching. Confirm identity separately. |

<details>
<summary>Optional check · Was the last call made after WhatsApp synced?</summary>

If the device exposes an individual WhatsApp Contacts sync action and it is already enabled, the owner may choose to run it once. Pending changes can propagate. Compare a **new** call made after the sync with the baseline. A pre-sync history item cannot establish whether refreshing worked. Avoid removing the account or resetting contacts as a diagnostic shortcut.

</details>

**Continue if** the same person appears on separate cards under different names. If the native card is correct and only an overlay disagrees, start with [troubleshooting](#troubleshooting).

## 2. Connect the phone

Use a trusted computer. The examples use Git, Bash on Linux, Python 3.10+, JDK 17, OpenSSL, zip, Android Platform Tools, Build Tools 36.0.0 and SDK platform `android-37.2`. Put `adb` and the JDK on your PATH. Set `ANDROID_HOME` to the absolute SDK directory.

```bash
git clone https://github.com/sametcn99/android-caller-name-mismatch.git
cd android-caller-name-mismatch
```

Run the remaining commands from this directory in **one Bash session**. The later steps reuse variables. Stop if a command fails.

Use a trusted computer and a data-capable cable. Install Android Platform Tools if needed. On Arch, the package is `android-tools`. An existing SDK copy works too. Enable ordinary USB debugging in Developer options and accept the host key on the unlocked phone. The additional Xiaomi security toggle was unnecessary for the investigation.

```bash
adb version
adb -d get-state
adb -d shell getprop ro.product.model
adb -d shell getprop ro.product.device
adb -d shell getprop ro.miui.region
adb -d shell getprop ro.build.version.release
adb -d shell getprop ro.build.version.sdk
adb -d shell getprop ro.build.version.incremental
adb -d shell getprop ro.mi.os.version.name
adb -d shell getprop ro.build.version.security_patch
```

The expected state is `device`. A file transfer connection can work without an ADB interface. Resolve an unauthorized state on the phone. Disconnect extra USB devices to avoid operating on the wrong target. Avoid publishing the output of `adb devices -l`, which can include serials.

<details>
<summary>Optional · Identify the default dialer and call screening services</summary>

```bash
for role in DIALER CALL_SCREENING CALL_REDIRECTION SMS; do
  echo "$role"
  adb -d shell cmd role get-role-holders "android.app.role.$role"
done
adb -d shell cmd telecom get-default-dialer
for action in InCallService CallScreeningService; do
  adb -d shell cmd package query-services --brief -a "android.telecom.$action"
done
for app in com.google.android.dialer com.google.android.contacts com.android.providers.contacts; do
  echo "$app"
  adb -d shell dumpsys package "$app" | grep -m1 'versionName='
done
```

The first command lists current role holders. A service query lists possible handlers. Multiple handlers may exist without being active. Some ROMs omit individual shell subcommands. Check Default apps in Settings when necessary.

</details>

<details>
<summary>Optional · Check shell access without listing any contacts</summary>

```bash
adb -d shell 'content query --uri content://com.android.contacts/contacts --projection _id --where "_id=-1"'
adb -d shell 'content query --uri content://com.android.contacts/raw_contacts --projection _id --where "_id=-1"'
```

An empty result is expected when a query is allowed. A security exception says the shell cannot use this path. It says nothing about the existence of a contact. In the case study a package permission listing looked permissive even though the actual provider rejected the shell.

Do not dump the address book, notification shade, UI hierarchy, sync history or call log into an issue. The original comparison used a local in-memory filter. The distributed app needs no call log permission. You can compare the visible call card manually.

</details>

## 3. Run the audit

The [build script](android/build.sh) produces two separate apps. The default audit app requests only contact read access. The repair app is optional. Both editions of this repository were compiled and signature-checked. The original field tool ran on the reference phone. These revised builds have not been tested on a physical device.

Build the audit APK first. The target API is 36 and the minimum is 30. No Gradle or network download runs during the build.

```bash
java -version
adb version
test -f "$ANDROID_HOME/platforms/android-37.2/android.jar"
bash android/build.sh audit
```

The script prints the signed APK path and the permissions reported by aapt2. The audit edition must request only READ_CONTACTS. Use the path printed by your build in the following example.

```bash
adb -d install --no-incremental /path/to/audit.apk
adb -d shell am start -W -f 0x10008000 -n org.example.callerstudy/.Probe --es op audit
```

Allow reading contacts on the phone. Wait for END. The app has no launcher icon. Its activity requires the caller to hold DUMP, which an authorized ADB shell typically holds. The APK does not request DUMP. The launch flags start a fresh instance so the previous operation cannot swallow a new intent.

If the OEM refuses USB installation, use a local file transfer and the standard installer only when the device owner permits it. Do not disable platform protections. See [installation issues](#troubleshooting).

**Read the phone screen before proceeding.** These counters describe the live audit.

| Screen result | Next action |
|---|---|
| `diff=0` | Stop. The scan found no conflicting lookup titles in its scope. |
| `diff` is positive, `candidates=0` | Stop. No pair passed the filters. Check the skip reason. |
| `candidates` is positive | Back up the contacts. Each proposed pair still needs individual review. |
| An error appears or `END` is missing | Resolve the error before making changes. |

<details>
<summary>Counter reference · Audit, backup and verification</summary>

| Counter | Meaning |
|---|---|
| multi | Normalized numbers associated with more than one aggregate card |
| diff | Multi-card numbers with two or more distinct lookup titles |
| skipped | Conflicting numbers rejected by the candidate filters |
| candidates | Pairs eligible for human review |
| planned | Count saved in a particular private snapshot |
| verified | Saved pairs verified in this invocation |
| allRules | Google–WhatsApp keep-together rules seen on the device, including pre-existing ones |
| googleOK | Such pairs sharing a card with Google as its title source |

A zero conflict count covers the numbers and profiles accessible to this app. It does not test hidden work profiles, blocked SIM queries or every dialer. Keep the audit as the stopping point if the evidence does not match this case.

</details>

## 4. Back up the contacts

> [!IMPORTANT]
> The repair app creates a plaintext snapshot of the accessible address book, including records outside the selected pair. Keep it private. Only proceed on a device you are authorized to manage.

Export the relevant accounts using the owner's usual trusted method. Confirm that the export opens locally. Record the current account labels and intended grouping. CSV or vCard may omit application-specific fields and linkage rules. A copy of the provider data complements the account export.

Build the repair APK and replace `/path/to/repair.apk` below with the path it prints. The repair build requests both READ_CONTACTS and WRITE_CONTACTS. Its package is separate from the audit build. Android's write permission is broader than this tool's one-pair policy. Review the [source](android/Probe.java) first.

```bash
bash android/build.sh repair
```

```bash
adb -d install --no-incremental /path/to/repair.apk
component=org.example.callerstudy.repair/org.example.callerstudy.Probe
adb -d shell am start -W -f 0x10008000 -n "$component" --es op backup
```

The first backup writes an app-private snapshot. Further backup invocations reuse it. The screen shows a digest and planned count. No contact rule changes at this step. Stop if the displayed count or source mix is unexpected. The snapshot can be large because Data rows include binary fields. Check available space first.

### Copy the snapshot and verify its integrity

Run this from the checkout root in one Bash session. The file goes into a new private directory outside the repository. Use encrypted storage on a shared workstation. Keep the path private.

```bash
umask 077
mkdir -p "$HOME/.local/share"
vault="$(mktemp -d "${HOME}/.local/share/contact-review.XXXXXXXX")"
snapshot="$vault/snapshot.json"
adb -d exec-out content read --uri content://org.example.callerstudy.repair.backup/snapshot > "$snapshot"
read -r -p 'Enter the SHA-256 shown on the phone: ' digest
python3 -B tools/review.py "$snapshot" "$digest"
```

If any command fails, stop. Never use the digest of an unverified download as a substitute for the independently displayed value. A digest checks byte integrity, not identity or authenticity.

## 5. Review one pair

The [offline validator](tools/review.py) checks the structure, source rows, account types, membership, phone-row presence, ID reuse and rule conflicts. You still need to confirm the person's identity.

Open the snapshot in an offline editor. Find the `plan` array. Its first entry has index `0`, the next has index `1`, and so on. The index is specific to this snapshot. It is different from an Android contact ID.

| Check | What must be true |
|---|---|
| `google` | The account and title are the ones you want to keep. |
| `wa` | The WhatsApp row belongs to that same person. |
| `phones` and `number` | Complete numbers agree under the intended country rules. There is no extension or shared line. |
| `members` | You recognize every existing source, including any Meet or Telegram entries. |

**Stop if any answer is uncertain.** Avoid editing the contact or triggering a sync between review and linking. Never upload the snapshot.

## 6. Link the records

This operation changes how Android groups two raw records. Other apps may show the combined card or a different photo. It can affect which actions appear on that card. No source name is overwritten. Run only after an authorized person has reviewed this specific pair.

```bash
read -r -p 'Reviewed plan index: ' index
[[ $index =~ ^[0-9]+$ && $digest =~ ^[0-9a-f]{64}$ ]] &&
adb -d shell am start -W -f 0x10008000 -n "$component" \
  --es op link --es digest "$digest" --ei index "$index" --ez reviewed true
```

If the command produces no output, check the index and digest format. Use only decimal digits for the index and the exact 64 hexadecimal characters for the digest. Grant Contacts access if Android asks. Wait for END. A successful command launch only means Android opened the activity. Look for verified=1 on a single link operation. A stale plan, error, stopped marker or unexpected title requires inspection.

The original investigation used a pilot followed by two batches. This edition takes one reviewed index per command. Test the result before considering another index.

## 7. Test both directions

```bash
adb -d shell am start -W -f 0x10008000 -n "$component" --es op check
```

Wait for `END` and read the results before starting the next command. The check covers the entire saved plan, so other unprocessed pairs may appear as `unmatched`. Now rescan the live provider.

```bash
adb -d shell am start -W -f 0x10008000 -n "$component" --es op audit
```

- [ ] The reviewed pair passes verification and the Google title is preserved.
- [ ] The live conflict count drops for the repaired number.
- [ ] A new outgoing call shows the expected name.
- [ ] A new incoming call shows the expected name.
- [ ] Both new history entries agree with the call screens.
- [ ] The correct name survives an ordinary sync cycle.

Older history entries can retain their cached titles. A successful provider check alone cannot confirm what the caller sees on screen. If the result is correct, skip to [cleanup](#clean-up). If the title changed unexpectedly, stop before processing anyone else.

## Undo a link

Use this only if you intend to remove the specific rule you just created. Confirm that `index` still refers to that pair in the original snapshot.

The example only accepts pairs with no prior exception. Undo asks Android to return the chosen pair to automatic aggregation. It checks the saved digest, current title and membership, source identities and rule before acting.

```bash
[[ $index =~ ^[0-9]+$ && $digest =~ ^[0-9a-f]{64}$ ]] &&
adb -d shell am start -W -f 0x10008000 -n "$component" \
  --es op undo --es digest "$digest" --ei index "$index"
```

Look for `rule cleared`. Repeat the audit and inspect the cards. Automatic grouping may keep them together or allocate different card IDs. This is not a full database restore. If the original verification fails, the link path attempts to clear the rule after two failed result checks. An exception or process interruption can prevent that fallback. The guarded undo may also refuse a changed identity. Inspect the current rules before any further action.

Keep the app and its snapshot until verification and any rollback are complete. The app cannot import an external snapshot after uninstall. See [cleanup and retention](#clean-up).

## Clean up

Keep a verified private backup until the owner has finished testing. Revoke Contacts access in App info when no longer needed. Uninstalling the lab app removes its private snapshot and access to its in-app undo function. It does not request reversal of the provider links. Remove transferred APK copies and temporary signing material according to your retention policy. Never delete the only recoverable copy of a backup.

For temporary access to contacts in another account, consider a private browser session instead of registering that account for device synchronization. Confirm contact sync settings before adding an account. Keep an independent owner-controlled export. After device migration, test one known number in both directions before making changes.

<details>
<summary>Privacy · What the app reads and stores</summary>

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

</details>

<details>
<summary>Privacy · Before sharing diagnostics or opening an issue</summary>

1. Start from a clean checkout. Keep working data and screenshots outside it.
2. Inspect the staged file list with `git diff --cached --name-only`, then review the staged text locally.
3. Exclude APKs, signing material, contact exports, backup digests, IDs, device serials, logs, UI dumps, call times and actual names or numbers. Even a hash of a phone number may be guessable.
4. Use symbolic labels and aggregate counts. A device model and software build can still narrow the population. Share only with permission.
5. If a private file was committed, stop before publishing. Removing it from the latest tree does not erase Git history.

</details>

## Troubleshooting

| Observation | Interpretation and next action |
|---|---|
| USB file transfer works, ADB cannot see the phone | Check the data cable, ordinary USB debugging, unlocked screen and host authorization. |
| INSTALL_FAILED_USER_RESTRICTED | The owner or device policy blocked installation. If allowed, transfer the APK with a trusted local file manager and open the installer on the device. Stop if policy forbids it. |
| INSTALL_GRANT_RUNTIME_PERMISSIONS denied | Avoid automatic grants. Install normally and use the permission dialog. |
| Touch injection denied | The user can tap the relevant UI. A terminal multiplexer cannot grant device permissions. |
| No icon after install | Start the explicit component from step 3 or 4. Audit and repair have different package IDs. |
| SecurityException while opening Contacts | Recheck the actual permission grant in App info. A shell query and an app query run under different identities. |
| No candidate despite a wrong title | Check a separate profile, unsupported country format, number extension, existing aggregation rule or caller ID overlay. Avoid loosening matching rules to force a result. |
| Same number, two rows from one account | Check for a shared business line or a legitimate duplicate. This guide cannot choose the owner. |
| Multiple Meet rows | Each must match the number and already belong to one of the two cards. Do not delete Meet contacts to reduce the count. |
| Google title changes after linking | Stop. Check NAME_RAW_CONTACT_ID and the exception status. The provider determines the preferred name. |
| error record changed | Sync or a manual edit may have invalidated the snapshot. Recheck identity and preserve the old backup. Never force an index from another plan. |
| Output stops before END | Wait for the activity to finish before starting the independent check. An unmatched result can also mean a committed rule failed title or membership checks. Preserve the snapshot and do not retry the write. |
| History is still wrong | Compare a new call, the current card and a new lookup. Avoid clearing the entire history. |
| A correct result later regresses | Recheck the raw IDs, rule and name contributor. Account recreation can replace raw rows. Never replay an old identifier. |

Some devices restrict access to the SIM, enterprise directories or a dialer's private storage. No root, bootloader change, ROM modification or direct database editing was used. A matching provider result with an incorrect in-call overlay points to a different investigation. Record the affected app versions and sanitized counts for a vendor report.

## Device and results

**Reference case · 16 December 2026**

| Component | Observed value |
|---|---|
| Retail device | Xiaomi Redmi Note 14 Pro+ 5G |
| Model and codename | 24115RA8EG · amethyst |
| Region | TR |
| Operating system | Android 16 · API level 36 |
| Xiaomi software | HyperOS 3.0 · OS3.0.307.0.WOPMIXM |
| Security patch property | 2026-09-01 |
| Root | No |
| Google Phone | com.google.android.dialer · 250.0.1037633866-publicbeta |
| Google Contacts | com.google.android.contacts · 4.93.26.1025195930 |
| Contacts Provider | com.android.providers.contacts · 16 |
| Android Telecom | com.android.server.telecom · 16 |
| Dialer and screening roles | Google Phone |
| SMS role | Google Messages · com.google.android.apps.messaging |
| Call redirection role | No holder reported |
| Host | Omarchy on Arch Linux · Linux 7.3.6-17-omarchy |
| USB tooling | Android Debug Bridge 1.0.41 · Platform Tools 37.0.3 |
| Local build | JDK 17 · Build Tools 36.0.0 · Android SDK platform android-37.2 · target API 36 |

These values describe one installation. A beta dialer was present. No version comparison established a beta regression or a Xiaomi-specific defect.

<details>
<summary>Investigation timeline and earlier attempts</summary>

A second person's Google account had temporarily synchronized contacts to the device. Some shared numbers had different names. After account removal, the unwanted entries disappeared from the usual Contacts view. Fresh incoming calls, outgoing calls and call history still showed the alternate name. Messages, Contacts and the WhatsApp chat showed the preferred name.

The user had already removed the account, reinstalled Contacts, cleared local app data for Contacts and Phone, cleared Contacts Storage, and deleted old calls. The problem survived. These are historical observations. Repeating them risks losing device-only state.

| Step | Observation | Consequence |
|---|---|---|
| Establish USB access | The host first saw MTP only. After USB debugging and host authorization, ADB reported an authorized device. | No system-wide package installation was needed. |
| Identify handlers | Google Phone held both relevant roles. Xiaomi InCallUI, Google services and other call services were also installed. | Package presence alone could not identify the name source. |
| Test provider access | The shell received a security exception for Contacts, RawContacts, PhoneLookup and the SIM provider. A limited call log query worked. | Use the public provider through a permissioned app. Keep the shell boundary intact. |
| Compare cards | The latest outgoing call had a matched number, cached name and lookup URI. The card opened through Phone matched that title. The card opened directly in Contacts had the same number and a different title. | Two independently accessible identities explained why clearing history failed. |
| Identify the source | The alternate card showed WhatsApp. The lookup key was consistent with that source. A later raw-row query confirmed it. | The account label and row mattered more than the short hash. |
| Refresh WhatsApp contacts | A user-triggered sync appeared between two outgoing calls. Both retained the alternate title and source. | A sync event alone did not repair aggregation. |
| Inspect storage | A permissioned probe found two different aggregate IDs. Only one appeared in the ordinary contacts query. Both appeared in PhoneLookup. | Investigate the grouping before altering any source data. |
| Pilot | Link one Google row to the corresponding WhatsApp row. Check name selection and three number formats. | Fresh outgoing and incoming call screens and the two new history entries agreed with Google. |
| Expand | Five straightforward pairs passed. Fourteen other numbers involved Meet records. Thirteen had conflicting lookup titles. | Verify membership before linking those thirteen. Leave the same-title case untouched. |

</details>

### First contact

```mermaid
flowchart LR
  Q["One dialed number"] --> A["Card A · preferred name"]
  Q --> B["Card B · alternate name"]
  A --> G["Google raw contact"]
  A --> T["Telegram raw contact"]
  B --> W["WhatsApp raw contact"]
  G -. "Explicit link between raw IDs" .-> W
```

The labels below are invented for this explanation. Card letters do not encode device IDs.

| Source | Card | Displayed title | Additional finding |
|---|---|---|---|
| Google | A | Preferred | Supplied the aggregate title |
| Telegram | A | Preferred | Already grouped with Google |
| WhatsApp | B | Alternate | Active row, also returned by phone lookup |

For international, domestic and national significant forms, the lookup sequence was A, B, A, B. Four rows represented two distinct cards. The call resolved to B even though A appeared first in the probe. No general row-order rule follows from that observation.

### Results across the address book

The first scan counted 120 distinct Turkish mobile numbers under its normalization rules. Twenty appeared on multiple cards. Nineteen had different displayed names. The two broader snapshots each contained 333 active raw rows and 1,599 data rows. These counts measure different objects. One person can contribute several raw records and many data fields.

| Pass | New links | Running total | Validation |
|---|---:|---:|---|
| Pilot | 1 | 1 | Both real call directions, history and lookup |
| Simple pairs | 5 | 6 | Aggregate, name contributor and lookup |
| Meet-associated pairs | 13 | 19 | Same checks plus existing membership |

The last independent read returned the following aggregate counters. The last saved plan contained thirteen pairs. The rule audit covered all nineteen.

```text
planned=13
verified=13
multi=1 diff=0 skipped=0 candidates=0
allRules=19 googleOK=19
```

An intermediate scan compared raw labels. The final scan compared names returned by PhoneLookup. This distinction explains why one additional number could have differing internal labels without a caller-name conflict.

### What remains unknown

The alternate Android record and its selection by the call history were observed. The repair removed the ambiguity and fixed the pilot. The original transfer of the alternate name into WhatsApp remains a plausible history. Neither the private WhatsApp database nor Google Phone's ranking logic was inspected. No physical calls were placed to the other eighteen contacts. Persistence after an account reimport, storage reset or major upgrade was not tested.

## How Android matches contacts

| Android object | Role | Pitfall |
|---|---|---|
| RawContacts._ID | One record from one source account | This is the ID required by an aggregation exception. |
| RawContacts.CONTACT_ID | The current aggregate containing the raw row | Aggregation can change it. |
| Data.RAW_CONTACT_ID | Connects names, phone rows and other fields to a source | DATA1 means different things for different MIME types. |
| Contacts.NAME_RAW_CONTACT_ID | The raw row contributing the visible name | Joining rows does not guarantee the selected title. |
| PhoneLookup.CONTACT_ID | One matching aggregate for a number | Repeated result rows need deduplication. |
| Calls.CACHED_LOOKUP_URI | Contact reference cached on a call | A previous call may retain an older reference or title. |

See Android's [Contacts Provider overview](https://developer.android.com/identity/providers/contacts-provider), [Contacts](https://developer.android.com/reference/android/provider/ContactsContract.Contacts), [RawContacts](https://developer.android.com/reference/android/provider/ContactsContract.RawContacts), [PhoneLookup](https://developer.android.com/reference/android/provider/ContactsContract.PhoneLookup) and [Calls](https://developer.android.com/reference/android/provider/CallLog.Calls).

A contacts list and a number lookup answer different questions. In the pilot, an ordinary Contacts query returned the Google aggregate while a number query returned that aggregate and an independent WhatsApp aggregate. The precise reason for the list omission was not established. The additional source remained active after the temporary Google account had been removed.

The [AOSP caller information query](https://android.googlesource.com/platform/frameworks/base/+/1dcdbb5af50053613d01710123b45e2463350ac7/telephony/java/com/android/internal/telephony/CallerInfoAsyncQuery.java) illustrates an enterprise-aware lookup path. The sample app uses the personal profile's standard lookup URI. Neither establishes the ordering policy of the proprietary Phone app.

<details>
<summary>Why the WhatsApp label was a clue and how the source was confirmed</summary>

A historical [AOSP lookup key implementation](https://android.googlesource.com/platform/packages/providers/ContactsProvider/+/refs/heads/security-pi-release/src/com/android/providers/contacts/ContactLookupKey.java) combines the account type and account name into a 12-bit value. Many accounts can map to the same value. An apparent WhatsApp match helped narrow the search, but we confirmed the source by reading the row. Treat lookup keys as opaque in reusable tools.

Meta describes [independent contact storage in WhatsApp](https://engineering.fb.com/2024/10/22/security/ipls-privacy-preserving-storage-for-your-whatsapp-contacts/). This makes different app and device views plausible. It does not prove where a particular name originated. Google's [caller ID explanation](https://support.google.com/phoneapp/answer/3459196?hl=en) made external business matching a lower priority once a local card reproduced the exact alternate name.

</details>

### Follow the code

Read [Probe.java](android/Probe.java) alongside these steps.

1. **Group numbers.** `numbers()` reads phone MIME rows and groups source IDs. `key()` handles Turkish mobile forms with country code, domestic trunk prefix and national digits. It falls back to Android E.164 formatting with region TR. Extensions and unsupported strings may be skipped. For another region, review both normalization and verification before use.
2. **Count cards and titles.** `plan()` counts distinct aggregate IDs and the distinct labels returned by PhoneLookup. Repeated rows do not multiply candidate counts. Two cards with one title need no intervention for this symptom.
3. **Constrain membership.** `valid()` requires the Google and WhatsApp rows. Extra matching rows must be Meet records already attached to one of those cards. `state()` also allows an existing Telegram member on the Google side. It checks the Google name contributor, the WhatsApp phone values and existing exceptions. It rejects unsafe combinations rather than guessing.
4. **Freeze and review.** The repair snapshot includes source versions, membership, phone fields and current rules. Immediately before a write, the probe reads them again. A difference stops the operation. Independent queries can race with synchronization. Avoid editing records or starting sync during a run.
5. **Link.** Android accepts an update to [AggregationExceptions](https://developer.android.com/reference/android/provider/ContactsContract.AggregationExceptions) using two raw IDs. The sample never issues an update to a name, phone or sync account.

```java
ContentValues values = new ContentValues();
values.put(AggregationExceptions.RAW_CONTACT_ID1, whatsappRawId);
values.put(AggregationExceptions.RAW_CONTACT_ID2, googleRawId);
values.put(AggregationExceptions.TYPE, AggregationExceptions.TYPE_KEEP_TOGETHER);
int changed = resolver.update(AggregationExceptions.CONTENT_URI, values, null, null);
```

6. **Verify independently.** `verify()` checks the rule, shared aggregate, previous membership, exact title, contributing raw ID and every returned lookup row. Turkish mobile numbers get three forms. Other supported numbers get the canonical form only. A positive update count alone is insufficient.

An aggregation exception is a local relationship. Recreating account rows can invalidate it. The provider chooses the name. If a join changes that name unexpectedly, stop and inspect the result instead of renaming a source to hide the mismatch.

## Offline tests

From the repository root, run these commands with Python 3.10 or newer. They require no phone, credentials or third-party libraries.

```bash
python3 -B tools/demo.py
python3 -B -m unittest discover -s tests -v
```

```text
Before       2 card(s), 2 title(s) -> review
After        1 card(s), 1 title(s) -> already grouped
Leave alone  2 card(s), 1 title(s) -> no conflicting title
```

The [demo](tools/demo.py) models the decision with synthetic labels. The [test suite](tests/test_study.py) checks the model and snapshot validator. [Distribution checks](tests/test_repository.py) validate internal links and the default permission boundary. None of these tests places a call or modifies a device.

[Back to the steps](#follow-the-guide)
