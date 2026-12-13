# Privacy boundary

Nearby devices access is requested on scan. No internet, location, telemetry, external storage, account or remote API. No raw packet logging. Activity uses FLAG_SECURE and disables backups. Session state is cleared on stop, including the device list. Android controls radio, pairing and system logs. Device names and strings are untrusted. Proximity and UUID hints cannot authenticate ownership.

Only standard notification configuration is written. Do not approve unexpected bond changes, send vendor commands, flash firmware or access vendor services. Never publish biometric captures, secrets, addresses or signing material. Before persistence, review private storage, retention, local deletion, backup exclusions, Keystore-backed key handling and opt-in export. Debug builds are debuggable and intended for testing on trusted phones.

## EPOCH Health 0.2 journal

Only explicitly saved manual entries persist in app-private SharedPreferences. They are excluded from cloud backup and device transfer by manifest and extraction rules. Entries remain until individually deleted or app data is cleared. No additional app-level encryption is applied. This debug build is unsuitable for sensitive long-term storage. BLE readings stay in memory and are cleared on stop. Unsaved form fields can remain in memory while the activity is retained. Do not use real personal values in test reports.
