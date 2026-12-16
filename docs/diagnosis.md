# Read-only diagnosis

[Guide](../README.md) · [Data model](provider.md) · [Build and repair](repair.md)

## 1. Establish a baseline

Choose one consenting test contact. Open the card from Contacts and then from a new call in Phone. Record only a local comparison such as "same number, different title, second card labeled WhatsApp." Check the account label, linked accounts and the normal message thread. A chat title alone cannot identify which underlying Android record supplied the call title.

| What you observe | Next check |
|---|---|
| Only old history is wrong | Inspect a fresh call before considering any edits. |
| New calls are wrong in both directions | Compare both cards and inspect lookup results. |
| An overlay shows the wrong label but the native call card is right | Identify the screening and overlay apps. |
| A number belongs to a household, business switchboard or reused SIM | Stop automatic matching. Confirm identity separately. |

## 2. Connect one authorized USB device

Use a trusted computer and a data-capable cable. Install Android Platform Tools if needed. On Arch, the package is `android-tools`. An existing SDK copy works too. Enable ordinary USB debugging in Developer options and accept the host key on the unlocked phone. The additional Xiaomi security toggle was unnecessary for the investigation.

```sh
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

## 3. Identify which app handles each role

```sh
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

## 4. Probe permissions without enumerating contacts

```sh
adb -d shell 'content query --uri content://com.android.contacts/contacts --projection _id --where "_id=-1"'
adb -d shell 'content query --uri content://com.android.contacts/raw_contacts --projection _id --where "_id=-1"'
```

An empty result is expected when a query is allowed. A security exception says the shell cannot use this path. It says nothing about the existence of a contact. In the case study a package permission listing looked permissive even though the actual provider rejected the shell.

Do not dump the address book, notification shade, UI hierarchy, sync history or call log into an issue. The original comparison used a local in-memory filter. The distributed app needs no call log permission. You can compare the visible call card manually.

## 5. Separate synchronization from aggregation

If the device exposes an individual WhatsApp Contacts sync action and it is already enabled, the owner may choose to run it once. Pending changes can propagate. Compare a **new** call made after the sync with the baseline. A pre-sync history item cannot establish whether refreshing worked. Avoid removing the account or resetting contacts as a diagnostic shortcut.

## 6. Run the audit APK

Follow the [build instructions](repair.md) for the audit variant. The screen prints counts and reason codes. It never needs the target's name or phone number as a shell argument.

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
