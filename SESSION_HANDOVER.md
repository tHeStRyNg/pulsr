# 0.9.2-dev · Passive WHOOP BLE protocol logger

Owner requested detailed decoded debug-level capture exported to Android Downloads as a log file. Implemented manual Start/Stop passive capture and Save debug log to Downloads. A single on-device read-only session subscribes to WHOOP vendor notify channels 0003/4/5/7, never sends vendor commands; logs malformed-frame/CRC, timing, raw unsigned header/command/event fields only, and user-data-redacted payloads. Writes capped private no-backup file; separate MediaStore Downloads export. No new permission to repeat the original trial, SYNC-09 or send payload probes. Offline command-payload CRC matrix explicitly does not connect to BLE. Build version 0.9.2 code21, package unchanged. Release only with matching debug.keystore privately signed, never upload keystore to GitHub. After install: close nRF Connect, connect WHOOP, start passive trace, let it receive normal traffic, stop, export log to Downloads and upload text only. User should inspect file and may redact any details they consider sensitive.

# 0.9.1-dev · Offline diagnostic repair (#29)

0.9.0 owner report: all WHOOP notify subscriptions succeeded, a CRC-valid 20-byte reply on 0003 was classified as a failure for opcode 96, GATT write-success callback wasn't recorded before close. Opcode 22 not sent, no type-47 records. Exact firmware status wasn't exported; that code cannot be recovered. This is *not* evidence that the failure was merely a timing issue. New code isolates write callback vs firmware reply, tracks status hex/pending, and gates 22 on both explicit successes. It does not reset or reauthorize `history-sync-trial-09`, the original `history-trial-08` or archive. Version code 20, 0.9.1-dev, same package and original signing key for in-place update. No further owner device trial authorized. Do not ask for repeated hardware attempt without renewed explicit approval. Next step CI, offline tests and signed APK. Private repository migration postponed at owner's request.

# EPOCH HEALTH 0.9.0-dev · SYNC-09 handover (2026-12-16)

Separate owner authorization: one manually confirmed 96 → 22 on owned WHOOP firmware 50.44.1.0 after completed range probe, with no retries, ACK or other strap commands. Reservation `history-sync-trial-09` is new and persistent before command 96; **do not change** existing `history-trial-08` used flag, `history-08.bin` archive, phone data or package `org.epochhealth.storage`. Trial time cap 30s including setup; maximum intake 64 KiB; first END/disconnect. New frames quarantine only in `noBackupFilesDir/history-sync-09.bin`. Sync GATT response vs WHOOP response are separately reported. Hardware outcome unknown until physical attempt. GitHub CI key does not match original signer; downloaded debug artifact must be signed locally with original uploaded `debug.keystore`, never commit key or passwords. No merge/release without owner approval.

# 0.8.9-dev · Passive subscription evidence

Branch android/cccd-visibility-0.8.9 stacked on ci/offline-history-validation-0.8.8. Implements explicit CCCD request/confirmation states for 2A37 and 0003/0004/0005/0007 (no new BLE writes, history requests, subscriptions or record import). Adds synthetic tests and report v4. Physical OnePlus Nord CE5 validation and CI result must be recorded separately; do not claim either before verification. Follow docs/BLE_CHANNELS.md and docs/TESTING.md. The 0.8 history one-shot remains used; do not repeat. Preserve main, signing and private phone data. No merges or release without approval.

# 0.8.8-dev · Passive BLE channel monitor

Local 0.8.8 build 17 passed 64 JVM tests, both assemblies, signature check and lint with three warnings. Same signing certificate as local 0.8.7. Phone acceptance pending.

Branch android/channel-monitor-0.8.8 based on #51. See #52 and docs/BLE_CHANNELS.md for phone checks. Do not repeat the one-time trial. No new BLE requests or subscriptions.

# 0.8.7-dev · Build 16

Local build passed with 61 JVM tests, zero lint errors and three warnings. Both debug APKs assembled. Signing key matches local 8.0.6. No handset run.

Branch android/overnight-0.8.7 stacked on #49. Phone procedure in docs/TESTING.md. #50 needs owner coverage checks. #48 temperature and state fields need real private records. No new BLE requests. The prior trial remains spent. Local APK android/EPOCH-HEALTH-0.8.7.apk.

# Research #48 · Gen5 metric evidence

Branch android/metric-evidence based on #47. Read docs/WHOOP5_METRICS.md. Next step is offline field validation. The one-time trial remains spent. No APK changes.

# 8.0.6-dev · Monday–Sunday sleep debt

Check #46 zoom, selected minute and placeholder lanes on Sleep. No stage estimates.

Check #45 on Home in all three chart ranges. 1h and 24h use interval start times.

Branch android/monday-debt-8.0.6 stacked on #44. Check Home and Sleep against docs/TESTING.md for #41. Physical UI verification pending. No BLE changes.

# 8.0.5-dev · Wrist motion research

Branch android/wrist-motion-8.0.5 stacked on #42. Both #42 CI checks passed. See #43 for outstanding acquisition and validation. This version only processes existing archives. Keep the prior trial spent. Check Health for missing-data behavior and follow docs/TESTING.md.

# 0.8.4 · Weekly sleep debt and experimental RMSSD

Branch android/sleep-debt-0.8.4 stacked on #39. Issues #41 and #27 await phone validation. Local android/EPOCH-HEALTH-0.8.4.apk code 13 matches previous local signer. 53 tests passed, lint had three warnings, both debug APKs built. Run android/gradlew from android as ./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest. Check CI on the branch and follow docs/TESTING.md. No instrumented run or new hardware trial.

# 0.8.3 · Temporary screenshot access

Branch android/screenshots-0.8.3 stacked on #37. Local android/EPOCH-HEALTH-0.8.3.apk version code 12 uses the 0.8.2 key. Device → Privacy → Allow screenshots. Resets on pause. Local build, lint, both debug assemblies, 49 JVM tests and signature verification passed. Owner screenshots received. Both inferred sleep boundaries manually verified for one night. See #38 for remaining checks. No BLE changes or additional trial approval.

# 2026-12-15 · 0.8.2 overnight review

Review only. Both 0.8.2 build checks passed on 4ab7f76. Owner manually confirmed automatic sleep detection on one night. Closed #11 for detection and moved remaining validation to #38. Updated #24 and #29. No new trial. No raw reports in Git. Previous pause remains in effect for development.

The two exports share the same cached range and last historical trial. The standard HR counter increased without new retry events. Command notifications reached 124 bytes on this connection. MTU unreported. No evidence of offline history transfer. Next review #38 and #27 before reporting accuracy or recovery.

## Prior pause by owner · EPOCH HEALTH 0.8.2

Stop all work until owner resumes. Branch android/link-0.8.2, pushed APK source 4ab7f76, draft PR #37. Signed local android/EPOCH-HEALTH-0.8.2.apk version code 11 matches 0.8.1 signer. Local 48 tests passed, lint 0 errors and 3 warnings. Remote push initially failed resolving dependencies and was retried. Verify final Actions state on resume. No merge, release, deployment or new device trial.

Latest research saved in [issue #29](https://github.com/tHeStRyNg/pulsr/issues/29#issuecomment-7703989885). Entitlement is plausible but unverified. No ADB needed. Last trial consumed, no repeats. Next only after resume review any new owner reports. This pause checkpoint is local to avoid triggering CI.

## Earlier · 0.8.2 BLE link diagnostics

Branch android/link-0.8.2 stacked on #36. Local signed android/EPOCH-HEALTH-0.8.2.apk (version code 11). Gradle offline tests, lint and debug assemblies passed. Hardware test pending per docs/TESTING.md. No new WHOOP commands. Request only two redacted text snapshots on the same connection around the optional Android link-size and range checks. The trial summary is historical. No new history attempt authorized. No automatic import or validated overnight outcome.

## Earlier · 0.8.1 field report review

Branch android/history-evidence-0.8.1 based on #35. No APK change. The private exports were reviewed locally. Command accepted, 20 bytes, no START, no history frames, timeout. Reservation consumed. Never repeat the trial or request raw files. No new approval. See #29 and docs/HARDWARE_COMPATIBILITY.md.

Next establish whether the prior phone database was retained during upgrade. Seek the Sleep tab outcome after a qualifying overnight recording. Review timing and notification routing offline before proposing any further hardware work. Aggregate reports cannot determine cause. Keep #10, #11, #29, #30 and #31 open.

## Earlier · EPOCH Health 0.8.1

Branch android/sleep-0.8.1 stacked on #34. Commits 003e898 and 30bdf68. Local android/EPOCH-Health-0.8.1.apk version code 9, signed with the 0.8 key. Header family v0.08. See docs/TESTING.md and docs/DATA_MODEL.md. Gradle test, lint and both assemblies passed locally. Three Python replay tests passed. Synthetic rendered preview checked. No connected validation.

No manual entry. Sleep estimates require recording nearby and clear boundaries. Review real results under #11. The one-shot history test now appears directly below the range card in Device. Do not repeat if previously used. Look for a redacted report from the owner, then document trial outcomes in #29. No offline import, ACK or firmware change authorized. Check CI before integration.

## Earlier · EPOCH Health 0.8

Branch android/pulse-0.8 stacked on android/daily-0.7 (#33). Commits e457801 and 03d790d. Local android/EPOCH-Health-0.8.apk. Local debug and instrumentation assembly, lint (10 KTX suggestions), 42 JVM/Robolectric and 3 Python tests passed. The synthetic dashboard image in docs/android is an actual Robolectric rendering. No connected hardware test. Check PR runs for remote validation.

One manually confirmed history trial authorized. Read AGENTS.md, docs/TESTING.md and docs/WHOOP5_PROTOCOL.md before any further action. The attempt ends recording. Preserve the installation and one-shot flag. Ask for the redacted text report only. Check request acceptance, START, layouts, candidate count, match counts and any cursor changes. Never assume an empty strap from a timeout. More attempts and automatic sync require separate approval. No merge or release.

## Earlier · EPOCH Health 0.7 preview

Branch android/daily-0.7 based on android/diagnostics-0.6 (#32). Daily phone calculations 9a1b90d and link timing ab75d46. Local android/EPOCH-Health-0.7.apk is signed with the local 0.6 key. Build with JDK 17 and SDK 36 per docs/TESTING.md. 37 JVM/Robolectric and three Python tests passed. Lint passed with eight KTX suggestions. Instrumentation assembled only. Check GitHub Actions before integration.

Physical acceptance pending. Test settings, daily minutes across restarts and timing per docs/TESTING.md. The owner's priority is automatic strap sync. This build has no history transfer. #29 still requires specific trial approval and firmware safety evidence. See docs/WHOOP5_PROTOCOL.md and #30. Keep raw data private. No merge or release.

## EPOCH Health 0.6 export review

Five private text exports reviewed locally. Four distinct range readings form a consistent chain of three estimate changes. The write position advanced and trim stayed fixed. The estimate grew at about one unit per second across mixed connectivity. No payload, sensor timestamp or verified offline duration. No overnight conclusion. Do not publish files or individual measurements.

Next work on #24 and #25: report range snapshot age separately from current phone coverage. Track elapsed time from deliberate stop to reconnect separately from connected time, plus any intervening retries. Use monotonic durations, no identifiers or absolute timestamps. Invalidate on process restart or identity change. Test stale previews and repeated exports before asking for a controlled repeat. No history command approved.

The export path and HR restoration after retries have hardware evidence. #26 negative paths, #27 RR quality and #31 upgrade continuity remain open. See ROADMAP.md for remaining scope. The checklist below is retained for repeat testing.

## Previous test plan

Branch `android/diagnostics-0.6`, build commit `b03e30d`, [draft PR #32](https://github.com/tHeStRyNg/pulsr/pull/32), [PR CI passed](https://github.com/tHeStRyNg/pulsr/actions/runs/49250961040). Partial hardware evidence above. Earlier entries below are historical.

## Next session

1. Read AGENTS.md, PROJECT_MEMORY.md, ROADMAP.md and the [#25 checklist](https://github.com/tHeStRyNg/pulsr/issues/25#issuecomment-7693555006). Use local 0.6 over local 0.5. Stop competing recorders. No ADB required.
2. Identify baseline, post-disconnection and morning text reports by test phase. For the controlled test, query and save, stop recording for 15 minutes while wearing the strap, reconnect in the same app process, explicitly query again and save separately. Compare with an equal connected interval when available. Never infer a disconnected interval from overnight totals alone.
3. Overnight keep recording with Bluetooth on, phone nearby and screen locked. In the morning preview and save before stopping or reconnecting. No new query needed for phone statistics. If a report is missing, analyze available evidence and flag the limitation.
4. For #24 review retries, restorations, longest interruption, HR/RR coverage and internal gaps ≥60 seconds. Account for deliberate stops and overlapping 24-hour windows. Distance is an unconfirmed explanation. For #25 compare elapsed time, estimate delta, write and trim movement only with matching baselines. Check errors under #26. Keep files outside Git and post only redacted conclusions. Close only owner-verified scope.
5. Decide whether a private opt-in event timeline (#24) would clarify gaps. History retrieval (#29) requires separate approval and a cursor safety review. Only pursue reconciliation (#30) with verified payloads. No firmware changes, merge or release.

## Earlier sessions

# Android handover · 2026-12-13

Branch android/diagnostics on tHeStRyNg/pulsr. f57cc64 established Gradle and CI, 7e5f056 added diagnostics, 0f3a064 fixed SDK setup and permission test compilation, ccf4906 added API 33 callback handling and launcher and backup resources.

Clean local build on WSL2 with JDK 17 passed 81 tasks, three JVM tests, lint (seven version warnings), APK and test APK assembly, and debug signature verification. The manifest contains scan and connect permissions without internet or location. Instrumentation compiled only. Initial CI failed on the retired tools package. [Corrected CI](https://github.com/tHeStRyNg/pulsr/actions/runs/49146309613) passed. Check [branch runs](https://github.com/tHeStRyNg/pulsr/actions/workflows/android-ci.yml?query=branch%3Amain) for the current artifact and reports.

From ~/repos/pulsr use docs/TESTING.md. This session used temporary JDK and SDK under /tmp/sdk. Set JAVA_HOME, PATH and ANDROID_HOME if starting a fresh shell. Local output is android/app/build/outputs/apk/debug/app-debug.apk. Use gh run list -R tHeStRyNg/pulsr --branch main for remote status.

One owner reported successful Android installation, WHOOP 5.0 discovery, connection and live BPM after about five seconds. The owner previously reported an inactive subscription. Keep #1 open for service inventory, optional RR, permission handling and reconnect checks. See docs/HARDWARE_COMPATIBILITY.md. No proprietary writes authorized. Continue #2 with synthetic replay tests and a lossless repository, and #3 with independent Swift fixtures. No deployment, merge or release.

## EPOCH Health 0.2 · current

b9ffefc implements estimates and sample aggregation. 7bb66e7 adds EPOCH Health, Journal, Health, Home and Device screens. Local lint passed with eight warnings. Nine JVM tests passed including two API 35 Robolectric tests for navigation, demo separation and journal recreation and deletion. No new phone test. Local signed APK copy is android/EPOCH-Health.apk. GitHub produces EPOCH-Health-debug. Tests need Maven access on a fresh machine. See docs/TESTING.md. Next test EPOCH Health with Pulsr Lab disconnected. Check first HR, chart, session minutes and optional RR. Prior owner evidence is for the earlier build. Review journal storage before long-term use. No release or merge.

## EPOCH Health 0.4 · current

2917b02 service and local recorder, ac0cd4a isolated R18 parser, 1b37d74 Healthspan and monitors. Code on android/diagnostics in PR #8. Twenty local JVM tests passed after isolating the fixture database from the application startup database. Lint passed with five local KTX suggestions. Both APKs compiled, debug signature verified. Simulated API 35 screenshot in docs/android. No physical validation on 0.4. Latest local copy android/EPOCH-Health.apk.

Owner requested GitHub issue tracking. #1 closed manually verified, remaining checks in #17. See docs/TESTING.md for the foreground service and overnight procedure. Ask for redacted results only. After owner reports, update #9 with exact coverage and follow-up gaps. No cloud auth, proprietary commands, deployment, merge or stable release.

## Paused at owner request · 0.5

GitHub main now points at the former Android branch (5ca66e5). PR #8 closed during promotion. Local changes saved without starting a new CI run. Original 4341fde remains an ancestor. #9 closed manually verified. #4 and #10 need status updates on resumption. Check git status and git log before continuing.

Local signed test copy android/EPOCH-Health-0.5.apk, ignored by Git, package org.epochhealth.storage. 32 local JVM tests passed, lint and both APK assemblies passed, apksigner verify passed. No physical strap test or 0.5 CI yet. No history records accessed. On resumption review and push the saved changes, verify GitHub Actions artifact and update issue #10. Do not merge further work without approval.

Device · 0.5 → Check strap storage → Query range explicitly subscribes to command replies, sends HELLO then GET_DATA_RANGE only after validated success. Compare estimated count and positions across two manual checks of the same device with a disconnected interval. No automatic retries of the probe. Synthetic frame tests and offline replay comparison only. No transfer, acknowledgement or flashing. Keep captures private. Physical NAND location of the ring is unverified. See docs/STORAGE_PROBE.md.

## Unreleased · Offline history audit (#29, #30)

Owner screenshots confirm 0.5 range metadata on 50.44.1.0 and gaps in phone reception. See docs/STORAGE_PROBE.md for the local aggregate analyzer and tests. Three synthetic tests passed. Physical extraction remains BLOCKED. No payloads received or transfer commands added. Track hardware checks in #24–26 and distribution in #31.

## 0.6.0-dev · android/diagnostics-0.6

Local android/EPOCH-Health-0.6.apk signed with the same certificate as local 0.5. Package org.epochhealth.storage, version code 6. Gradle offline testDebugUnitTest (35 passed), lintDebug, assembleDebug, assembleDebugAndroidTest and apksigner verify succeeded. No connected test. Verify remote CI before integration. Use the local APK to preserve existing data. Never uninstall on conflict.

Device → Run analysis → Query range → Preview report → Save report. See docs/TESTING.md. Await owner verification of the file picker, retry behavior and comparison. Only metadata approved. No history transfer, main merge or stable release.
