# Privacy boundary

Nearby devices access is requested on scan. No internet, location, telemetry, external storage, account or remote API. No raw packet logging. Activity uses FLAG_SECURE and disables backups. Session state is cleared on stop, including the device list. Android controls radio, pairing and system logs. Device names and strings are untrusted. Proximity and UUID hints cannot authenticate ownership.

Only standard notification configuration is written. Do not approve unexpected bond changes, send vendor commands, flash firmware or access vendor services. Never publish biometric captures, secrets, addresses or signing material. Before persistence, review private storage, retention, local deletion, backup exclusions, Keystore-backed key handling and opt-in export. Debug builds are debuggable and intended for testing on trusted phones.

## EPOCH Health 0.2 journal

Only explicitly saved manual entries persist in app-private SharedPreferences. They are excluded from cloud backup and device transfer by manifest and extraction rules. Entries remain until individually deleted or app data is cleared. No additional app-level encryption is applied. This debug build is unsuitable for sensitive long-term storage. BLE readings stay in memory and are cleared on stop. Unsaved form fields can remain in memory while the activity is retained. Do not use real personal values in test reports.

## Recorder and optional local fields · 0.4

This supersedes the session-only behavior above. Selecting a strap starts recording HR and any delivered RR in app-private SQLite. Age, optional VO₂ reference, manual journal inputs and opt-in cycle start dates are private preferences. No extra encryption layer. Backup rules exclude preferences and databases. Debug access can expose local data. Use a trusted test phone. Notification contents omit BPM, identity and addresses.

Records older than seven days are pruned at startup and approximately hourly during recording. Inactive installs may retain older records until the next launch. Stop recording, then Health → Clear all saved HR and RR to delete readings. Delete journal dates individually. Healthspan → Remove age profile clears the age and norm. Cycle history → select a date → Remove this date. Uninstall or clear storage to remove all app data. No export or migration between preview installations. On-device screening, emergency alerts and clinical advice are unavailable.

## 0.8 history sample

The one-time trial can retain up to 64 KiB of sensitive records, including unknown fields, in app-private no-backup storage. No additional encryption layer. Keep the debug phone trusted. The sample is separate from the seven-day phone database and persists until manually removed under Device or app data is cleared. Clear saved HR does not remove it. Removal preserves the trial reservation and aggregate report. The user-selected text export includes counts, technical outcomes and layout IDs, never raw records or candidate values. The file picker may offer cloud destinations. Prefer local Downloads.

## 0.8.1 manual fields retired

Previously saved journal and profile preferences remain private and are ignored. No migration or deletion occurs. The Sleep tab recalculates from local BLE observations. Never clear app storage to repeat the trial. Earlier manual feature instructions no longer describe this UI.

## 0.8.3 foreground screenshot option

Android [FLAG_SECURE](https://developer.android.com/security/fraud-prevention/activities) is set at launch. The Device privacy switch temporarily removes it, including for screen recording and casting. Consent is memory-only and resets on activity pause. System or work-profile restrictions can still prevent capture. Screenshots are outside app storage and may be backed up by the phone's photo provider. Crop identifiers and keep screenshots private.

## 0.9.0 SYNC-09 private source frames

The one-time manually authorized 96 → 22 test uses a new persisted reservation independent of the already-consumed 0.8 trial. Received CRC-valid historical frames (if any) are capped at 64 KiB and saved separately in no-backup app storage; no extra encryption is applied. The human-readable diagnostic report exports only counts, response outcomes, status and frame layout identifiers. Do not send the private archive, keys, databases, bluetooth MAC, signing key or passwords through GitHub or public logs. Neither the test nor the debug app guarantees nondestructive on-device history cursors. No acknowledgments or automatic import.
