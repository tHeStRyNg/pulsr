# Diagnostic acceptance · issue #1

## Build

Use Linux, JDK 17, Android SDK 36, build tools 35.0.0 and ANDROID_HOME. From the fork checkout on android/diagnostics run

```sh
cd android
./gradlew lintDebug testDebugUnitTest assembleDebug assembleDebugAndroidTest
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify app/build/outputs/apk/debug/app-debug.apk
```

CI publishes the debug APK and reports. Builds use local debug keys, so signatures vary. This is a repeatable build recipe without a byte identity guarantee. Run `./gradlew connectedDebugAndroidTest` only on a designated test device for the manifest permission test. JVM tests cover flags, unsigned and wide values, energy offsets, multiple RR values, contact loss, truncation and bounds.

## Phone test

1. Use a BLE phone with Android 12+. Obtain the artifact from this fork's successful [workflow](https://github.com/tHeStRyNg/pulsr/actions/workflows/android-ci.yml). Extract the ZIP. Open EPOCH-Health.apk and temporarily permit the file manager to install unknown apps if prompted. Revoke that permission afterwards. Different debug keys may prevent in-place upgrades. Keep any existing data before removing a prior install.
2. Turn off internet access and leave Bluetooth on. Wear the charged strap near the phone. Stop competing BLE connections if possible. Keep existing bonds intact. Do not reset, forget or reconfigure the strap. Cancel unexpected pairing prompts and record that pairing was requested.
3. Disconnect Pulsr Lab first. Open EPOCH Health. Expect a dash. Try demo, confirm the synthetic label and exit. Tap Device → Scan nearby. Deny Nearby devices once and check the explanation. Grant it in Settings if needed. With Bluetooth disabled expect a prompt to enable it.
4. Enable Bluetooth and tap Scan nearby. Wait up to 20 seconds. Look for a known name or a possible WHOOP hint. Confirm identity independently before tapping. If unsure, stop. Record absence separately from a connection failure.
5. Select the strap. Expect discovery or a specific error within 20 seconds per request. Scroll through services. Note whether 180D / 2A37, 180A, 180F and fd4b0001 appear. Missing optional values should remain dashes. Device strings are self-reported.
6. Remain foreground for 60 seconds. Distinguish subscribed with no packets from live BPM. Note presence of RR separately. Compare privately to a second monitor if available. Silence for 10 seconds after live data must clear BPM. Absence of standard HR is a useful result.
7. Disconnect, rescan and repeat. Toggle Bluetooth off during a connection and observe the error. Background the app and reopen. Expect no retained readings. This build requires manual reconnection.

Report only redacted outcomes. Include OS, firmware version if available, whether subscription was inactive and whether an existing bond was present. Never post raw logs or personal measurements.

## EPOCH Health preview checks

- Keep Pulsr Lab installed as a fallback. The new package requests its own Nearby devices permission. Confirm the launcher name and that Home starts without scores on a fresh install.
- While connected, switch to Home for two minutes. Check the live chart and Health screen. The chart ends at the last received sample. Current BPM must clear on timeout. Leaving the app or rotating ends the session.
- Optional journal test. Use only known values and skip missing inputs. Never substitute RMSSD for overnight SDNN. Save a manual entry, reopen the app and verify the entry persists. Delete that entry and check the corresponding score clears. Demo must be read-only.
- For session strain, enter today's known resting HR in Journal and save. Supply maximum HR and formula in Health. Keep receiving live BPM across two UTC minute boundaries. Each minute with at least 30 distinct sampled seconds counts once. Disconnect and confirm the session score clears.
- No background collection, daily strain, accuracy, battery-life or all-firmware acceptance is implied. Debug key changes can require a new install that erases local entries. This preview has no export.
