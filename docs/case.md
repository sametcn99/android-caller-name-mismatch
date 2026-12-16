# Case record | 16 December 2026

[Guide](../README.md) · [Reproduce the diagnosis](diagnosis.md)

## Environment observed over USB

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

## What the user saw

A second person's Google account had temporarily synchronized contacts to the device. Some shared numbers had different names. After account removal, the unwanted entries disappeared from the usual Contacts view. Fresh incoming calls, outgoing calls and call history still showed the alternate name. Messages, Contacts and the WhatsApp chat showed the preferred name.

The user had already removed the account, reinstalled Contacts, cleared local app data for Contacts and Phone, cleared Contacts Storage, and deleted old calls. The problem survived. These are historical observations. Repeating them risks losing device-only state.

## Investigation log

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

## Evidence from the pilot

The labels below are invented for this explanation. Card letters do not encode device IDs.

| Source | Card | Displayed title | Additional finding |
|---|---|---|---|
| Google | A | Preferred | Supplied the aggregate title |
| Telegram | A | Preferred | Already grouped with Google |
| WhatsApp | B | Alternate | Active row, also returned by phone lookup |

For international, domestic and national significant forms, the lookup sequence was A, B, A, B. Four rows represented two distinct cards. The call resolved to B even though A appeared first in the probe. No general row-order rule follows from that observation.

## Accounting for the results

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

## Confidence and limits

The alternate Android record and its selection by the call history were observed. The repair removed the ambiguity and fixed the pilot. The original transfer of the alternate name into WhatsApp remains a plausible history. Neither the private WhatsApp database nor Google Phone's ranking logic was inspected. No physical calls were placed to the other eighteen contacts. Persistence after an account reimport, storage reset or major upgrade was not tested.
