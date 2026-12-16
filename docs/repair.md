# Repair lab | One reviewed pair

[Diagnosis](diagnosis.md) · [Privacy](privacy.md) · [Failure modes](troubleshooting.md)

Use an isolated Android test environment with synthetic contacts first. Confirm the same person owns both records. Matching phone digits, especially shared lines or recycled numbers, do not establish identity. This lab assumes the desired title belongs to the Google record and the local numbering region is TR.

## 1. Build and run the read-only edition

The reference host used Bash, JDK 17, OpenSSL, zip, Android Platform Tools, Build Tools 36.0.0 and SDK platform android-37.2. Put the JDK and adb on PATH and set ANDROID_HOME to the absolute SDK directory. The target API is 36 and the minimum is 30. No Gradle or network download runs during the build.

```sh
java -version
adb version
test -f "$ANDROID_HOME/platforms/android-37.2/android.jar"
bash android/build.sh audit
```

The script prints the signed APK path and the permissions reported by aapt2. The audit edition must request only READ_CONTACTS. Use the path printed by your build in the following example.

```sh
adb -d install --no-incremental /path/to/audit.apk
adb -d shell am start -W -f 0x10008000 -n org.example.callerstudy/.Probe --es op audit
```

Allow reading contacts on the phone. Wait for END. The app has no launcher icon. Its activity requires the caller to hold DUMP, which an authorized ADB shell typically holds. The APK does not request DUMP. The launch flags start a fresh instance so the previous operation cannot swallow a new intent.

If the OEM refuses USB installation, use a local file transfer and the standard installer only when the device owner permits it. Do not disable platform protections. See [installation issues](troubleshooting.md).

## 2. Prepare a recovery path

Export the relevant accounts using the owner's usual trusted method. Confirm that the export opens locally. Record the current account labels and intended grouping. CSV or vCard may omit application-specific fields and linkage rules. A copy of the provider data complements the account export.

The repair build requests both READ_CONTACTS and WRITE_CONTACTS. Its package is separate from the audit build. Android's write permission is broader than this tool's one-pair policy. Review the [source](../android/Probe.java) first.

```sh
bash android/build.sh repair
adb -d install --no-incremental /path/to/repair.apk
component=org.example.callerstudy.repair/org.example.callerstudy.Probe
adb -d shell am start -W -f 0x10008000 -n "$component" --es op backup
```

The first backup writes an app-private snapshot. Further backup invocations reuse it. The screen shows a digest and planned count. No contact rule changes at this step. Stop if the displayed count or source mix is unexpected. The snapshot can be large because Data rows include binary fields. Check available space first.

## 3. Verify the copy before writing

Run this from the checkout root in one Bash session. The file goes into a new private directory outside the repository. Use encrypted storage on a shared workstation. Keep the path private.

```sh
umask 077
mkdir -p "$HOME/.local/share"
vault="$(mktemp -d "${HOME}/.local/share/contact-review.XXXXXXXX")"
snapshot="$vault/snapshot.json"
adb -d exec-out content read --uri content://org.example.callerstudy.repair.backup/snapshot > "$snapshot"
read -r -p 'Enter the SHA-256 shown on the phone: ' digest
python3 -B tools/review.py "$snapshot" "$digest"
```

If any command fails, stop. Never use the digest of an unverified download as a substitute for the independently displayed value. A digest checks byte integrity, not identity or authenticity.

The validator checks the structure, source rows, account types, membership, phone-row presence, ID reuse and rule conflicts. **Read the snapshot privately in an offline editor.** The validator does not decide whether the phone belongs to the same person.

Locate the zero-based array position in `plan`. Inspect its `google`, `wa`, `phones`, `number` and `members` entries. Check that the complete numbers match under the intended country rules, the accounts belong to the owner, the Google title is preferred and all other memberships make sense. Reject a shared number, unexpected account, extension, stale row or uncertain identity. Do not upload the file.

## 4. Link one pair

This operation changes how Android groups two raw records. Other apps may show the combined card or a different photo. It can affect which actions appear on that card. No source name is overwritten. Run only after an authorized person has reviewed this specific pair.

```sh
read -r -p 'Reviewed plan index: ' index
[[ $index =~ ^[0-9]+$ && $digest =~ ^[0-9a-f]{64}$ ]] &&
adb -d shell am start -W -f 0x10008000 -n "$component" \
  --es op link --es digest "$digest" --ei index "$index" --ez reviewed true
```

Use only decimal digits for the index and the exact 64 hexadecimal characters for the digest. Grant Contacts access if Android asks. Wait for END. A successful command launch only means Android opened the activity. Look for verified=1 on a single link operation. A stale plan, error, stopped marker or unexpected title requires inspection.

## 5. Verify the result

```sh
adb -d shell am start -W -f 0x10008000 -n "$component" --es op check
adb -d shell am start -W -f 0x10008000 -n "$component" --es op audit
```

Check validates every pair in the saved plan. Unprocessed pairs may still report unmatched. Audit recomputes the current counts independently. The next time a new outgoing and incoming test call is appropriate, verify both screens and both new history items. Older cached labels may remain. Recheck after an ordinary sync cycle. Only then consider another individually reviewed index. Never loop through all indexes blindly.

## 6. Undo a verified link

The example only accepts pairs with no prior exception. Undo asks Android to return the chosen pair to automatic aggregation. It checks the saved digest, current title and membership, source identities and rule before acting.

```sh
[[ $index =~ ^[0-9]+$ && $digest =~ ^[0-9a-f]{64}$ ]] &&
adb -d shell am start -W -f 0x10008000 -n "$component" \
  --es op undo --es digest "$digest" --ei index "$index"
```

Look for `rule cleared`. Repeat the audit and inspect the cards. Automatic grouping may keep them together or allocate different card IDs. This is not a full database restore. If the original verification fails, the link path attempts to clear the rule after two failed result checks. An exception or process interruption can prevent that fallback. The guarded undo may also refuse a changed identity. Inspect the current rules before any further action.

Keep the app and its snapshot until verification and any rollback are complete. The app cannot import an external snapshot after uninstall. See [cleanup and retention](privacy.md).
