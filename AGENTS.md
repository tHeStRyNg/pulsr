# Pulsr engineering rules

Develop Android on a dedicated branch of tHeStRyNg/pulsr. Preserve main, Git history, upstream MIT attribution, Shared, iOS and Watch. Use issue-linked commits and PR review. Require explicit approval for merging main, releases, costs, hardware modifications or disclosure of private data.

Read PROJECT_MEMORY.md, SESSION_HANDOVER.md and ROADMAP.md. Keep implementation and verification separate. Update these documents and CHANGELOG.md at significant handovers. Run docs/TESTING.md checks before pushing. Record failing tests honestly. No stable claim without physical acceptance.

Keep BLE and UI outside scoring. Follow Shared/ScoreEngine.swift and docs/ALGORITHMS.md. Use nullable measurements, source metadata, method-specific HRV and minute averages. Never mix demo with physical data. No account, telemetry or network by default. No captures, identifiers, signing keys, databases or credentials in Git.

The owner explicitly approved one opt-in WHOOP 5 storage-range probe in addition to standard HR CCCD configuration. Allow only the command-response notification subscription and cleanup, GET_HELLO (145) and GET_DATA_RANGE (34) after an explicit in-app confirmation on the selected strap. Never repeat on reconnect. Except for the one-time trial below, no record transfer. No acknowledgements, trim, time or configuration commands, firmware, reset, bond management, cryptographic bypass, cloud access or other unapproved writes. Review third-party rights before importing anything. Community hardware claims are leads only.

For 0.8 the owner explicitly approved one manually confirmed WHOOP 5 history trial on the selected device after successful range and cleanup. Subscribe to the command and data notifications and send command 22 once. Disconnect at first end marker, 64 KiB, 15 seconds or error, whichever comes first. No automatic repeats, acknowledgements, trim, clock, reset or firmware changes. Quarantine records locally, exclude from scoring and Git. The approval does not extend to further trials or automatic sync.

## 0.9.0 / SYNC-09 separate authorization (2026-12-16)

The owner explicitly authorized preparation of one further manually confirmed test on their own WHOOP 5.0 firmware 50.44.1.0: send 96 (enter high-frequency sync) followed once by 22 (historical data request) after subscriptions, with no retries or other vendor commands. New app-private one-use reservation before command 96, separate from already-consumed history-trial-08. Bound 30 s including setup, 64 KiB phone intake, first END or error. **No ACK (23), trim, clock, firmware, reset, command 97, pairing or account bypass.** No unapproved repeat, no assumptions about radio abort or cursor safety. Preserve existing app ID, signer and data. Exclude sensitive records from reports and Git. Hardware attempt awaits user installation and manual confirmation; source/CI success is not device success.

## 0.9.1 diagnostic-only continuation (2026-12-16)

Owner authorized continuing Android build on existing public development branch, with private repo migration deferred. The prior SYNC-09 on-device trial has been **consumed**. Only offline fix for command-response handling, numeric status diagnostics, callback ordering, and regression tests is authorized in this step. **Do not change or clear either one-use reservation or repeat 96/22 without new permission.** Preserve `org.epochhealth.storage`, original debug signing certificate and app data.

## 0.9.2 authorized passive logging (2026-12-16)

Owner requested decoded, detailed BLE debug log exportable to Android Downloads. This new feature is **receive-only for WHOOP vendor commands**; only opt-in GATT CCCD subscription writes are permitted. Redact raw biometric data, device IDs, tokens and proprietary payloads in exported log. Limit time, file size and buffered memory. The `tools/whoop5_offline_matrix.py` payload/CRC for-loop is OFFLINE ONLY and does not authorize hardware fuzzing, retries or any additional WHOOP command. Preserve both consumed trial flags, package ID and original signing certificate. No vendor 22/96/23/clock/trim/reset writes in passive mode.
