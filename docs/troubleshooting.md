# Troubleshooting and recurrence

[Guide](../README.md) · [Repair lab](repair.md)

| Observation | Interpretation and next action |
|---|---|
| USB file transfer works, ADB cannot see the phone | Check the data cable, ordinary USB debugging, unlocked screen and host authorization. |
| INSTALL_FAILED_USER_RESTRICTED | The owner or device policy blocked installation. If allowed, transfer the APK with a trusted local file manager and open the installer on the device. Stop if policy forbids it. |
| INSTALL_GRANT_RUNTIME_PERMISSIONS denied | Avoid automatic grants. Install normally and use the permission dialog. |
| Touch injection denied | The user can tap the relevant UI. A terminal multiplexer cannot grant device permissions. |
| No icon after install | Start the explicit component from the repair lab. Audit and repair have different package IDs. |
| SecurityException while opening Contacts | Recheck the actual permission grant in App info. A shell query and an app query run under different identities. |
| No candidate despite a wrong title | Check a separate profile, unsupported country format, number extension, existing aggregation rule or caller ID overlay. Avoid loosening matching rules to force a result. |
| Same number, two rows from one account | Check for a shared business line or a legitimate duplicate. This guide cannot choose the owner. |
| Multiple Meet rows | Each must match the number and already belong to one of the two cards. Do not delete Meet contacts to reduce the count. |
| Google title changes after linking | Stop. Check NAME_RAW_CONTACT_ID and the exception status. The provider determines the preferred name. |
| error record changed | Sync or a manual edit may have invalidated the snapshot. Recheck identity and preserve the old backup. Never force an index from another plan. |
| Output stops before END | Wait for the activity, then run the independent check. A crashed process can leave a write committed. |
| History is still wrong | Compare a new call, the current card and a new lookup. Avoid clearing the entire history. |
| A correct result later regresses | Recheck the raw IDs, rule and name contributor. Account recreation can replace raw rows. Never replay an old identifier. |

## Prevent another incident

For temporary access to contacts in another account, consider a private browser session instead of registering that account for device synchronization. Confirm contact sync settings before adding an account. Keep an independent owner-controlled export. After device migration, test one known number in both directions before making changes.

## Where this approach ends

Some devices restrict access to the SIM, enterprise directories or a dialer's private storage. No root, bootloader change, ROM modification or direct database editing was used. A matching provider result with an incorrect in-call overlay points to a different investigation. Record the affected app versions and sanitized counts for a vendor report.
