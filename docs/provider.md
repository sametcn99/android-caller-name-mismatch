# How the provider produced two plausible answers

[Case](case.md) · [Android implementation](../android/Probe.java) · [Repair lab](repair.md)

## Follow the identifiers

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

## Evidence that should carry less weight

A historical [AOSP lookup key implementation](https://android.googlesource.com/platform/packages/providers/ContactsProvider/+/refs/heads/security-pi-release/src/com/android/providers/contacts/ContactLookupKey.java) combines the account type and account name into a 12-bit value. Many accounts can map to the same value. An apparent WhatsApp match helped narrow the search, but we confirmed the source by reading the row. Treat lookup keys as opaque in reusable tools.

Meta describes [independent contact storage in WhatsApp](https://engineering.fb.com/2024/10/22/security/ipls-privacy-preserving-storage-for-your-whatsapp-contacts/). This makes different app and device views plausible. It does not prove where a particular name originated. Google's [caller ID explanation](https://support.google.com/phoneapp/answer/3459196?hl=en) made external business matching a lower priority once a local card reproduced the exact alternate name.

## Trace the implementation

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
