# Diagnostic acceptance · issue #1

## Build

Use Linux, JDK 17, Android SDK 36, build tools 35.0.0 and ANDROID_HOME. From the fork checkout on main run

```sh
cd android
./gradlew lintDebug testDebugUnitTest assembleDebug assembleDebugAndroidTest
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify app/build/outputs/apk/debug/app-debug.apk
```

CI publishes the debug APK and reports. Builds use local debug keys, so signatures vary. This is a repeatable build recipe without a byte identity guarantee. Run `./gradlew connectedDebugAndroidTest` only on a designated test device for the manifest permission test. JVM tests cover flags, unsigned and wide values, energy offsets, multiple RR values, contact loss, truncation and bounds.

## Phone test

1. Use a BLE phone with Android 12+. Obtain the artifact from this fork's successful [workflow](https://github.com/tHeStRyNg/pulsr/actions/workflows/android-ci.yml). Extract the ZIP. Disconnect other versions. Open EPOCH-Health.apk and temporarily permit the file manager to install unknown apps if prompted. Revoke that permission afterwards. Different debug keys may prevent in-place upgrades. Keep any existing data before removing a prior install.
2. Turn off internet access and leave Bluetooth on. Wear the charged strap near the phone. Stop competing BLE connections if possible. Keep existing bonds intact. Do not reset, forget or reconfigure the strap. Cancel unexpected pairing prompts and record that pairing was requested.
3. Disconnect Pulsr Lab first. Open EPOCH Health. Expect a dash. Try demo, confirm the synthetic label and exit. Check Device · 0.6, then tap Scan nearby. Deny Nearby devices once and check the explanation. Grant it in Settings if needed. With Bluetooth disabled expect a prompt to enable it.
4. Enable Bluetooth and tap Scan nearby. Wait up to 20 seconds. Look for a known name or a possible WHOOP hint. Confirm identity independently before tapping. If unsure, stop. Record absence separately from a connection failure.
5. Select the strap. Expect discovery or a specific error within 20 seconds per request. Scroll through services. Note whether 180D / 2A37, 180A, 180F and fd4b0001 appear. Missing optional values should remain dashes. Device strings are self-reported.
6. Remain foreground for 60 seconds. Distinguish subscribed with no packets from live BPM. Note presence of RR separately. Compare privately to a second monitor if available. Silence for 10 seconds after live data must clear BPM. Absence of standard HR is a useful result.
7. With notifications allowed, check for an active recorder notification. Note the saved seconds under Health. Switch to Chrome and email for five minutes. Reopen without scanning. Expect rising received seconds and live data. The history refresh interval is 30 seconds. Live BPM remains independent of coverage.
8. Lock for 15 minutes. Repeat the check. Turn Bluetooth off for one minute, restore it and wait up to two minutes. Expect the same strap to reconnect without filling the gap. If it fails, note the error and retry counter, stop and select again.
9. Tap Stop in the notification. Verify the radio disconnects and stays stopped, the active chart clears and saved history remains after reopening. Restart manually. After a successful short test, optionally record overnight with the phone nearby. Check Overnight on the wake date, missing periods and battery drain. This view cannot establish when you slept.
10. Only report pass/fail, OS, firmware if known, approximate gaps and battery behavior. Do not attach screenshots, personal health data or device identifiers.

Report only redacted outcomes. Include OS, firmware version if available, whether subscription was inactive and whether an existing bond was present. Never post raw logs or personal measurements.

## EPOCH Health preview checks

- Keep Pulsr Lab installed as a fallback. The new package requests its own Nearby devices permission. Confirm the launcher name and that Home starts without scores on a fresh install.
- While connected, switch to Home for two minutes. Check the live chart and Health screen. The chart ends at the last received sample. Current BPM must clear on timeout. Switching apps should retain the session. Explicit Stop ends it.
- Optional journal test. Use only known values and skip missing inputs. Never substitute RMSSD for overnight SDNN. Save a manual entry, reopen the app and verify the entry persists. Delete that entry and check the corresponding score clears. Demo must be read-only.
- For session strain, enter today's known resting HR in Journal and save. Supply maximum HR and formula in Health. Keep receiving live BPM across two UTC minute boundaries. Each minute with at least 30 distinct sampled seconds counts once. Disconnect and confirm the session score clears.
- No guaranteed background continuity, daily strain, accuracy, battery-life or all-firmware acceptance is implied. Debug key changes can require a new install that erases local entries. This preview has no export.

## Optional 0.4 checks

- Open Home → Explore synthetic demo → Health → Healthspan to preview the orb. Tap the age, pace or a contributor and switch the one-month and six-month views. Exit demo. Confirm synthetic data is absent from the real profile.
- Adult profiles need 21 recorded recovery dates per 31 days. Check Journal → Healthspan inputs. A missing metric must stay blank. Do not invent readings to unlock the display.
- Health includes manual BP and SpO₂, private cycle history and a resting check. Check input deletion locally. Start a resting check only with known resting and maximum HR. End before movement or sleep.
- If desired, set a personal activity limit during recording. Test notifications without changing activity to trigger them. Denied notification permission should disable reminders. Stop ends reminders. No cardiac or emergency monitoring.
- With recording stopped, clear all phone HR/RR records only if you intend to delete them. This should leave manual entries intact. Use a dedicated test profile for destructive tests.

## 0.6 diagnostic report

1. Stop the old recording, install the matching signed update and check that Journal and saved phone history remain accessible. Never uninstall to resolve a signature conflict.
2. Connect the strap. In Device choose Run analysis → Query range. Confirm that the result appears once, HR continues, and reconnecting does not issue a new command. Cancel unexpected pairing prompts.
3. Preview report, cancel, then reopen and Save report to local Downloads. Compare the saved text with the preview. Check that it omits device name, serial, address, timestamps, readings and journal. Check a failed query and picker cancellation. Saving requires no storage permission.
4. For a range comparison, stop recording, keep wearing the strap for 15 minutes, reconnect without killing the app and explicitly repeat step 2. Save the second report before disconnecting. Net change includes connected time and can reflect trim. No history is imported.
5. Separately test #24 with the active recorder and screen locked. Walk away and return. Check fresh HR and preview the report. Retries count failed link events. Restorations count only resumed valid HR after a retry. Longest interruption measures between valid samples across retries. Compare battery and coverage with a nearby control. Stop resets this session on the next start.

The watchdog retries after 45 seconds without HR packets. Retry delay is capped at 30 seconds. Android scheduling, connection setup and distance can prolong gaps. Coverage uses all local sessions over the preceding 24 hours, including intentional stops between samples. Never post reports publicly without reviewing them.

## 0.7 daily calculations and link timing

Install over local 0.6 with the matching key. Preserve the earlier version if installation fails. Use one wearer and one strap. Set today's resting HR in Journal, maximum HR and formula in Health → Daily strain. Record two full minutes, note qualifying minutes, stop, reopen and verify settings and minutes remain. Record another two minutes during the same local day. Allow 30 seconds for refresh. Qualifying minutes must include both sessions and exclude entirely missing minutes. Scores can remain flat for low exertion.

On a successful manual range check preview twice a minute apart. Snapshot age should increase even if positions stay fixed. Stop, wait, reconnect to the same device without killing EPOCH, then query manually. The measured app link gap should include the stopped interval plus connection setup. Never count this as proof of offline storage. No raw reports in GitHub.

## 0.8 history trial

Hardware validation required. The owner authorized one manual request. No automatic repeat. Update the matching local 0.7 installation with android/EPOCH-Health-0.8.apk. Never uninstall to overcome signature mismatch. Use only the intended owned WHOOP 5 with reported firmware 50.44.1.0. Keep the phone nearby and awake, stop competing clients and cancel any unexpected pairing request.

1. Connect and confirm live BPM. Inspect Home → 5m, 1h and 24h. Drag to freeze a reading and tap Resume. Open the dials to check journal-based trends and daily zones.
2. On Device choose Run analysis → Query range. Save a baseline report locally. If the check fails or cleanup is unconfirmed, stop. A range result alone does not request history.
3. Scroll up to Bracelet history → Try one history chunk. Request once only if you accept possible read cursor movement and interference with other clients. Keep the app open. Stop trial and disconnect cancels early. The app intentionally ends live recording on completion, error or limit. Budget includes setup. Never clear storage to repeat this operation.
4. Stay on Device. Inspect the last trial summary, including start, command acceptance, frames, layouts and candidate count. If a sample is available, use the slider to inspect possible readings. No observations are imported into scores. Blank results may reflect unsupported firmware or framing.
5. Preview and save the redacted report under another name. Reconnect manually for normal HR. If appropriate, manually query range once more and save a third report for the comparison. Stop if behavior is unexpected. Keep raw data private. The separate sample may be deleted under Device → Remove private sample → Delete from phone.

Check simulator tests for stale, malformed, fragmented and repeated frames. Neither a success response nor a matching BPM validates device time or completeness. No firmware writes or history acknowledgements.

## 0.8.1 automatic night

Install the same-key 0.8.1 update. Check the v0.08 label beside the date and the full patch number in Device. No manual entry fields should be present. Existing journal values must not fill blank scores. If the one-shot trial has been used, do not repeat it. Its controls now follow the range card.

Use the same WHOOP with firmware 50.44.1.0. Record continuously for at least 30 minutes before bed and 30 minutes after waking. Keep the phone nearby with Bluetooth on. The display can be locked. Check Sleep for covered minutes, plausible window boundaries and sleeping pulse. Compare with actual bedtime and wake time privately. Check for false estimates on resting evenings. Gaps, missing baseline or sparse RR should leave affected metrics unavailable. No automatic historical import. See docs/DATA_MODEL.md for thresholds.

## 0.8.2 Bluetooth channels

Keep the current installation and update with the same signing key. The history trial is spent. Do not run it again. No developer mode or packet capture is needed.

1. Connect to the selected strap. Wait for HR. Under Device → Bluetooth channels confirm the 2A37 counter advances.
2. Save a baseline text report on that link before any check. Unknown MTU means Android has not reported it.
3. Optional Check link size asks Android for 247 before range analysis. The OS may request another value. Wait for the callback. If setup times out recording ends. Reconnect manually and skip the size request if needed.
4. Run analysis → Query range once. After completion preview and save a second report while still connected. Confirm 0003 traffic and continuing HR. No history subscriptions are required. Zero traffic on 0004/5/7 is expected without subscriptions. The last trial section comes from a prior connection.
5. Reconnection should clear current-link statistics. Compare aggregate reports privately. Do not post addresses or raw packets. No payload delivery claim follows from a larger MTU.

## 0.8.3 capture check

Use the synthetic demo or a screen without private information. Confirm capture is protected at launch. In Device → Privacy enable Allow screenshots. Switch tabs and test a normal Android screenshot. Turn off the switch and verify protection. Enable it again, leave EPOCH HEALTH and return. Confirm the switch is off and screenshots are blocked again. No BLE commands or fresh device trial required.

## 8.0.6 sleep debt

Check Home and Sleep agree for the same local wake date. Open Show nightly changes. Missing days show a dash. Synthetic demo data stays separate. With five consecutive 6h 45m nights the running balance increases by one hour each night. An 8h 45m sixth night reduces it to four hours. Verify columns run Monday through Sunday, future days stay blank, the balance resets Monday, no advance credit accumulates and blank weeks do not show zero. No additional hardware trial needed.

Check Sleep and Health after recording overnight. Compare RMSSD in ms across both screens. Verify Sleep shows passing versus eligible blocks, a limited sample warning for one or two and a dash for zero. Check with demo off.

8.0.5 · Open Health → WHOOP steps outside demo. Without a recent usable archive expect seven dashes and Unavailable. No phone permission prompt. Future validation requires independent time-aligned bracelet records during rest, counted walks and stationary arm movements. Do not repeat a spent history trial.

8.0.6 · #45 · Drag across all three Home chart ranges. Check that time and BPM move together. At midnight check the local date changes. Missing bins should show time without BPM. Verify that Resume follows new data.

8.0.6 · #46 · On Sleep, select a recorded minute and zoom to 1h and 5m. Check the selected local minute stays fixed. Drag through a gap and verify no BPM appears. Move the slider to both ends. Awake, REM, Light and Deep must remain empty even during inferred sleep.

## 0.8.7 phone check

Install the locally signed build over local 8.0.6. Check Device version, history retention and demo off. On Sleep inspect a detected night. The average of sleeping minute means should be between the displayed extremes. Check Overnight breathing for minutes passed and compare the result with Health. Below the minimum expect a dash, including with pulse alone. Compare any qualifying nights with Show nightly rates. Verify that demo does not show the physical breathing estimate. Try an overnight recording with the phone in range if local data is sparse. This verifies display and coverage only. A separate time-aligned reference is required to test breathing accuracy. No new history trial. Without an existing private sample, expect no temperature or state data.

## 0.8.8 · #52

Follow [BLE channel checks](BLE_CHANNELS.md). Verify the HR counts grow, no unsupported measurements appear, preview matches the snapshot, disconnect preserves a previous summary and clearing removes it. Confirm unknown encryption on platforms without the status API. No additional hardware requests.

## 0.8.9 passive CCCD visibility

Verify on the owner's OnePlus Nord CE5 (reported Android 16/16.05) without changing device configuration. Record two minutes of live standard HR and inspect Device → BLE channel monitor. The report should show a confirmed 2A37 enable and show 0004/0005/0007 as not requested on that link. It must not infer notification state from 2902 presence. An optional already-authorized range check should show 0003 enabled and, after successful cleanup, disabled. Do not repeat the already-consumed one-shot historical transfer. Confirm version code 18, diagnostic report v4, and retention of existing phone data. If the install signature differs, stop instead of uninstalling. Only redacted reports are appropriate for engineering review.

## 0.9.0 SYNC-09 owner-initiated history feasibility test

Build branch `android/history-sync-trial-0.9.0` with `./gradlew lintDebug testDebugUnitTest assembleDebug assembleDebugAndroidTest` plus Python offline tests. CI debug artifacts are signed with a different certificate from the installed phone app: **never install the GitHub CI APK over the original**. Use the privately locally re-signed artifact only, with the original `debug.keystore`, then validate matching signing SHA-256 / exact package `org.epochhealth.storage` before installing. No keystore in Git or workflow. Keep version code 19.

1. In-place install without clearing data, confirm original 0.8 history trial report still present and previous HR/RR. Device → Scan → select owned WHOOP 5.0, firmware exactly 50.44.1.0. Disconnect competing BLE clients. Keep phone awake.
2. Device → Run analysis, confirm valid storage range and successful 0003 notification cleanup on this link. This step queries metadata, not history.
3. Read the warning and select **One-time sync-mode history test** only when ready. This permanently consumes the new SYNC-09 permission, even if Bluetooth fails. It enables 0003/4/5/7, issues 96 once, then after successful GATT write callback and a 500 ms delay issues 22 once. No auto retry or 23 ACK.
4. Automatic stop at first END / 64 KiB received / 30 seconds including setup / error. EPOCH disconnects. The strap may retain internal mode; no reset/exit command is sent. No guaranteed nondestructive effect on device cursors.
5. Export the **redacted** report only. Compare `Sync 96 GATT confirmed`, `WHOOP accepted`, `History 22`, `start seen`, `record frames` and `bytes received`. The raw test archive stays private on-device, outside the reporting format and phone observation database.
6. No further attempt or ACK unless separately discussed and approved. After a test, the button should stay unavailable across restarts and upgrades.

## 0.9.1 diagnostic-only software validation

Run `./gradlew lintDebug testDebugUnitTest assembleDebug assembleDebugAndroidTest`. Unit tests cover: response before write callback; timeout with no response; pending then success; failure and unsupported codes; split frames; corrupted checksums; wrong characteristic, sequence, opcode; GATT failure. No real wearable connected during CI. Check `versionCode=20`, `applicationId=org.epochhealth.storage` and matching local signing fingerprint before in-place installation. Both original one-shot flags must remain marked consumed after upgrade; **do not attempt new history transfer**.

## 0.9.2 passive log capture acceptance

On CI: `./gradlew lintDebug testDebugUnitTest assembleDebug assembleDebugAndroidTest` and `python3 tools/whoop5_offline_matrix.py` (local no hardware). Synthetic decoder tests check screenshot fixture command22 offsets, checksum, fragmentation, corrupted CRC, rate-limited buffers and redacted payloads. On phone: install in place with matched certificate (version code 21). Keep all prior phone records and consumed history-trial-08 and history-sync-trial-09 flags. Fully disconnect nRF Connect before using EPOCH. Connect WHOOP, tap **Start passive BLE capture**, confirm, let background standard HR/notifications flow, then tap Stop. Tap **Save debug log to Downloads** and inspect the resulting text before sharing. 10-minute auto cutoff; no history requests or sync command, no ACK and no automatic capture. A healthy passive link may emit no unsolicited historic records—that alone is not proof of no stored history.

Offline hypothesis generator `python3 tools/whoop5_offline_matrix.py > offline-matrix.txt` emits synthetic CRC-valid request variants only; there is intentionally no BLE/USB/network interface to execute them.
