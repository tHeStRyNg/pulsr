# Project memory

- Baseline 4341fde, MIT, upstream 0xCodez/pulsr. Development origin tHeStRyNg/pulsr, branch android/diagnostics. Fork issues enabled. Main unchanged.
- Goal is independent stock WHOOP 5 operation with inactive subscription. One owner reported successful Android installation, WHOOP 5.0 discovery, connection and live BPM after about five seconds. The owner previously reported an inactive subscription. Family hint fd4b0001 also appears in MG research. A visible advertisement, GATT connection, standard HR and vendor history are four independent outcomes.
- See [feasibility](docs/WHOOP5_PROTOCOL.md), [compatibility](docs/HARDWARE_COMPATIBILITY.md), [rights](docs/THIRD_PARTY_LICENSES.md), [architecture](docs/ANDROID_ARCHITECTURE.md), [data contract](docs/DATA_MODEL.md) and [privacy](docs/SECURITY.md).
- Legacy Pulsr Lab org.pulsr.diagnostics is session-only. Acquisition Instant is not sensor time. No stable device identity. RR availability does not establish SDNN parity. Swift source takes precedence over shorthand formula descriptions.
- Maintain a clean independent implementation. No research project is an Android dependency. Keep raw test data private. Future vendor work requires a separate evidence and authorization review.
- Android distribution name is EPOCH Health, package org.epochhealth.preview. Preserve Pulsr attribution. Release artifacts use EPOCH-Health-debug and EPOCH-Health.apk. Explicit manual journal saves are persistent and private. BLE remains foreground-only. See docs/DATA_MODEL.md for session coverage and early score semantics.

## Current recorder preview

0.4.0-dev supersedes the 0.2 limitations above. Distribution EPOCH Health, application ID org.epochhealth.recorder, Android 12+. App switching must not close GATT. Recorder service, SQLite seven-day phone coverage, local journal, optional cycle dates and new dashboards. Physical owner confirmation applies to original connection only. #1 closed manually verified. Keep #9 and #17 open. Add evidence to each issue and close only demonstrated owner-verified scope. Never expose private captures or values. No authorization for history command writes or destructive acknowledgements. EPOCH Age uses a transparent partial model documented in docs/DATA_MODEL.md. Account API reviewed in docs/WHOOP5_PROTOCOL.md, no integration enabled.

## Default branch and 0.5 checkpoint

The owner promoted android/diagnostics to main. All original history survives. GitHub closed PR #8 during the rename. #9 was confirmed by the owner on 0.4 and closed as manually verified. The owner authorized only the explicit opt-in storage range check described in AGENTS.md. No history transfers, trim, firmware modifications or device writes outside that scope. No physical result for 0.5 yet.

## Unreleased · Offline history audit (#29, #30)

Owner screenshots confirm 0.5 range metadata on 50.44.1.0 and gaps in phone reception. See docs/STORAGE_PROBE.md for the local aggregate analyzer and tests. Three synthetic tests passed. Physical extraction remains BLOCKED. No payloads received or transfer commands added. Track hardware checks in #24–26 and distribution in #31.

## 0.6.0-dev · Diagnostic export

The owner prefers phone-only diagnostics without developer mode. Device → Run analysis requires manual confirmation each time. Preview report freezes a redacted snapshot. Android's system picker saves plain text to a user-selected provider. Choose Downloads for local storage. No share or upload is automatic. The app uses the 0.5 package. Keep the local signing key private and out of Git. CI signatures differ. Retry waits cap at 30 seconds, packet silence triggers retry at 45 seconds. Neither is a guarantee of uninterrupted reception.

## Evidence boundaries · #24–25

0.4 app switching was owner verified. This does not validate overnight continuity. The 0.6 report summarizes phone reception and strap range metadata. It contains neither a strap file inventory nor historical records. Estimate growth cannot establish sensor contents, sample times, sleep stages or gap recovery. The binary history audit tool cannot parse these text exports.

## 0.6 report interpretation

A later preview can reuse the last range result while refreshing the 24-hour phone totals. This occurred in physical exports. Count each distinct probe once. Check that each estimate minus its reported delta matches the preceding estimate. The probe interval starts at the preceding successful query, never at export or disconnect. Retry events can precede one restoration. Monotonic HR-to-HR interruptions include endpoints while SQLite counts missing whole seconds between receipts. RR coverage counts seconds with any RR, not valid consecutive beats.

## 0.7 daily preview

Daily strain and zones read the phone database across sessions. Live trace remains session based. Diagnostics v2 measures monotonic time from local GATT release to connected callback across retries. Detection latency and other apps remain unknown. Only matched successful probes provide the comparison. See docs/WHOOP5_PROTOCOL.md for the unapproved history trial design.

## 0.8 pulse and history

Owner authorized one manual trial as specified in AGENTS.md. This supersedes the metadata-only restriction for that trial alone. App-enforced one-shot reservation, disconnect boundaries and limits are documented in docs/WHOOP5_PROTOCOL.md. Actual record delivery remains unverified. Review only the aggregate user-provided report. Never request private binary data on GitHub. The Home chart reads phone seconds. The separate Device chart presents unverified candidates. No automatic sync or score import.

## 0.8.1 owner direction

Keep the 0.8 dashboard. Show the version family beside the date. No manual entry in the normal Android experience. Preserve legacy data privately but ignore it in scoring. Sleep estimates come only from phone-recorded WHOOP 50.44.1.0 standard HR. A versioned provisional recovery proxy uses RR spread separately from SDNN. No new history permission. Both builds share the one-shot flag. No 0.8 report found during this change.

## 0.8.1 field evidence

Owner supplied the redacted exports. The authorized trial is consumed. No further request or resetting the reservation. All exported trial summaries agree on acceptance followed by timeout without a stream start or data. No archive exists from that outcome. Record estimate growth is independent of delivery. The phone totals differ sharply across versions. No reset cause is established. See docs/HARDWARE_COMPATIBILITY.md.

## 0.8.2 BLE link diagnostics

Current-link counters and an optional standard Android MTU check before the existing range flow. The saved 20-byte command response does not establish a 20-byte limit. The previous trial flag remains spent. No history repeat or third-party traffic capture.

Use EPOCH HEALTH in all current Android branding and EPOCH-HEALTH for APK and report filenames. Keep org.epochhealth.storage and the local signing key unchanged. Previous filenames and archived build notes refer to older versions.

Pause checkpoint · OpenStrap #673 reports absent history with successful commands on 50.43.1.0. NOOP #2890 reports a certificate counter on MG. Tether #59 reports a successful transfer on one WHOOP 5 with 50.44.1.0. Different devices and account states prevent a definitive diagnosis here. No device trial or firmware changes approved beyond the already consumed attempt.

## 2026-12-15 · 0.8.2 owner evidence

One automatic sleep detection confirmed by owner. No exported boundaries, stages or recovery score. A 124-byte command notification on the observed link rules out a universal 20-byte receive cap there. Earlier history timeout remains unresolved. See #38 and #29.

## 0.8.3 capture option

Device → Privacy → Allow screenshots. FLAG_SECURE resets on pause. Never request the unredacted Device screen. No BLE change.

## Sleep boundary verification · 2026-12-15

Owner confirmed both inferred onset and wake time matched recollection on one reviewed night. #11 remains closed. #38 remains open for other nights and false positives. No conclusion about excluded minutes or sleep stages.

## 0.8.4 · Rolling sleep debt

Owner clarified cumulative lost sleep across a week. Use the fixed 465-minute base and seven local wake dates. Extra sleep reduces existing debt only. Prior need adjustments and beat interval quality remain separate. See docs/DATA_MODEL.md and #41.

0.8.4 adds experimental median five-minute sleep RMSSD (#27). Uses existing stored RR, independent of sleep debt and recovery. No BLE changes.

#43 WHOOP-only steps. No phone input. Layout 18 counter semantics unverified. No new trial authorization.

8.0.6 supersedes #41 rolling debt with Monday–Sunday by local wake date. Reset the displayed balance on Mondays. Keep historical records and sleep scoring unchanged.

8.0.6 #45 and #46 use local phone time. Heart rate selections identify the interval start. The Sleep timeline shows inferred minutes only, separate from empty stage lanes.

#48 · R18 beat intervals likely use milliseconds. Standard HR uses 1/1024 second. State bits are not stages. See docs/WHOOP5_METRICS.md before extending Historical.kt.

0.8.7 returns to the requested numbering with build 16. #50 uses separate one-minute RR screening. No borrowing RMSSD or score baselines. #48 decodes independent archive candidates only. No new history access.

0.8.8 · #52. Monitor is passive. See docs/BLE_CHANNELS.md. Bond, active link encryption and application authorization are distinct. Keep the prior trial spent.

## 0.9.0 SYNC-09 authorization

Owner explicitly approved preparing a single-use 96 → 22 firmware 50.44.1.0 device trial, no ACK/trim/clock/reset/mode-exit and no retries. Distinguish this from consumed 0.8 history trial. Keep the package ID and signing cert used by owner's successful installed 0.8.9. Do not put keystore in GitHub. Only software build and synthetic tests are tool-verifiable; real strap outcome needs redacted owner report.
