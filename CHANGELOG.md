## 0.9.2-dev · Passive decoded BLE trace (#29)

- Manual opt-in passive WHOOP vendor notification trace (0003/0004/0005/0007) plus standard HR metadata, with stream reassembly, CRC16/CRC32 validation, parsed frame type, byte9 sequence candidate, command/event field and numeric response-field bytes. Capture has 10-min cap and 2 MiB / 20k-line output guard.
- The internal trace mirrors sanitized structured log lines to Android logcat and writes a bounded local plaintext log; separate Save to Downloads exports via Android MediaStore without extra storage permissions. The export contains no raw HR, RR, proprietary response payloads, device identifiers, addresses, names, session tokens or serials. No automatic uploads.
- This mode issues **no vendor command writes**; only CCCD notification subscriptions and their Android callbacks. No auto-retries, ACK, history request, sync/trim/reset or firmware changes. Does not reset either consumed one-shot flag.
- Added offline-only request candidate CRC/framing matrix (opcodes 22 and 96; varying payload and sequence; **no transmit capability**), and synthetic decoder regression tests including a checksum-valid user-supplied command-22 screenshot frame.
- Version 0.9.2-dev code 21, diagnostic report v7, package `org.epochhealth.storage`. Install over previous only with matching private signing certificate.

## 0.9.1-dev · 96 response accounting, no new history authorization (#29)

- Preserve the original 0.8 and SYNC-09 consumed flags, private archives and existing records.
- Record numeric WHOOP command result, pending replies and GATT callbacks independently, including response-before-write-callback ordering.
- Require both Android write success and explicit WHOOP response success before considering command 22; handle late replies after the 500ms gate.
- No additional commands, trial reservation, history ACK, trim, clock, firmware, mode-exit or automatic retries.
- Version code 20, report v6. Device history remains blocked pending separately approved physical test and verified full records.

# Android changelog

## 0.9.0-dev · SYNC-09 one-time history feasibility (#29)

- Owner-authorized manual 96 → 22 test with sequential CCCD callbacks, separately reserved single use, 500 ms sync write-to-history delay, 30s / 64 KiB / first-END stop and no auto retry. Does not alter or reset the original 0.8 consumed trial.
- Quarantines validated received frames separately, reports only aggregate statuses. No ACK, trim, clock, reset, mode exit or automatic import. Firmware 50.44.1.0 success not established.
- Version code 19, report v5. Installation requires locally matching key, not GitHub CI debug key.


## 0.8.9-dev · Build 18

- Track only EPOCH-queued CCCD enable/disable intents and Android GATT callbacks; distinguish not-requested channels from silent subscribed channels. No additional BLE subscriptions or commands (#52).
- Version diagnostic report v4 and extend synthetic tests for pending, failed, untracked and confirmed CCCD writes.
- Preserve Android tests, lint, APK signing verification and offline history-parser tests. Physical validation remains pending.


## 0.8.8-dev · Build 17

- Add passive channel classification, relative timings, Android link security status and previous-link summaries to Device and diagnostic report v3 (#52).

## 0.8.7-dev · Build 16 following 8.0.6

- Add Sleep pulse summaries and experimental RR breathing with coverage and history (#50).
- Separate temperature, state and optical diagnostics from cardiac validity in the private sample (#48).

## Unreleased research

- Document WHOOP 5 field evidence and local scoring differences in [the metric map](docs/WHOOP5_METRICS.md).

## 8.0.6-dev · Sleep and heart rate charts

- Add an interactive Sleep timeline with an inferred sleep band and empty stage lanes.
- Show local time and date beside selected BPM, with separate live reading and Resume button.
- Show sleep debt Monday through Sunday. Exclude future nights from coverage and start a new balance each Monday.

## 8.0.5-dev · Wrist motion research

- Add a seven-day chart of experimental historical counter changes to Health. No new device commands. Show full version beside date.

## 0.8.4-dev · Rolling sleep debt

- Show experimental overnight RMSSD and five-minute window coverage separately from the recovery baseline.
- Show a seven-night balance on Home and a nightly breakdown on Sleep. Track partial coverage, accumulated shortfall and repayments separately. Preserve existing sleep scoring.

## 0.8.3-dev · Screenshot controls

- Allow opt-in screenshots across tabs until the activity pauses. Protection remains enabled on launch.

## 0.8.2-dev · BLE link diagnostics
- Use EPOCH HEALTH for the launcher, dashboard, notifications, exported reports and CI artifacts. Preserve the application ID and local data.

- Report known channel properties, notification counts, byte totals, maximum size and first delivery delay on the current connection. Optional Android MTU check before range analysis. No new vendor commands.


- Record the history acceptance-only timeout and test that late frames cannot become imported data after timeout. No APK behavior changes.

## 0.8.1-dev · Automatic sleep preview

- Add the v0.08 family label beside the date. Keep the 0.8 dials and charts.
- Replace manual entry with Sleep. Ignore earlier journal and profile inputs without deleting them. Estimate sleep, sleeping pulse, RR variability and reference strain from local bracelet observations. No stage detection.
- Place the manual one-shot history trial under the range check. Preserve the existing trial reservation.

## 0.8.0-dev · Android hardware test

- Redesign Home with interactive score dials, seven-day sleep and recovery charts, zone bars and a scrubbable phone HR graph. See the synthetic Android rendering in README.
- Add a separate one-request WHOOP 5 history trial after explicit range and trial confirmation. Quarantine returned records, display recent layout 18 candidates and compare with local receipts. No automatic history sync, acknowledgement or score import.

## 0.7.0-dev · Android test build

- Restore daily phone strain and zone minutes across recording sessions and persist calculation settings.
- Show app link downtime between matched probes and export snapshot age. No new BLE commands.

## 0.6.0-dev · Android test build

- Document the overnight review and disconnected comparison for #24 and #25 in SESSION_HANDOVER.md. Partial field evidence reviewed. Offline duration remains unresolved.
- Preview and save a redacted text report in Android's file picker. Include range changes, reconnect outcomes and 24-hour phone coverage.
- Reduce the packet silence watchdog from 90 to 45 seconds and cap retry waits at 30 seconds. Battery and range testing pending.
- Reuse the 0.5 package and database. No history transfer, acknowledgements or firmware changes.

## 0.5.0-dev · Android test build

- Add the opt-in range query, fragmented reply decoding, phone coverage gaps and an offline replay check. Use a separate app ID from 0.4.

## 0.4.0-dev · Internal build

- Add independent EPOCH Age and pace, contributor history, manual health inputs, opt-in personal reminders, cycle intervals and resting stress check.
- Keep automatic sleep, medical screening and WHOOP account integration unavailable.

## 0.3.0-dev · Internal build

- Move Bluetooth recording out of the activity, retry the selected strap, and save HR and RR coverage locally. Add optional manual BP and SpO₂.
- Add isolated offline R18 validation with synthetic frames. No vendor commands.

## 0.2.0-dev · Unreleased

- Rename Android distribution to EPOCH Health with a new side-by-side package and icon.
- Add Home, Health, Journal and Device, five-minute charts, session strain, HR zones, manual morning estimates and seven-day trends.
- Add private manual journal save and deletion, synthetic preview and Robolectric tests.

## 0.1.0-dev · Unreleased

- Add Android 12+ Pulsr Lab, offline scan, GATT inspection and optional standard heart rate, battery, firmware and RR display.
- Add synthetic preview, diagnostic guide, protocol evidence register and CI debug builds.
- First owner-confirmed WHOOP 5.0 connection and live heart-rate display.
- No validated firmware combinations or stable Android releases.

## Unreleased · Offline history audit (#29, #30)

Owner screenshots confirm 0.5 range metadata on 50.44.1.0 and gaps in phone reception. See docs/STORAGE_PROBE.md for the local aggregate analyzer and tests. Three synthetic tests passed. Physical extraction remains BLOCKED. No payloads received or transfer commands added. Track hardware checks in #24–26 and distribution in #31.

## 2026-12-15 · Field evidence

- Owner verified automatic overnight detection on 0.8.2. Accuracy remains under review in #38. No runtime changes.
