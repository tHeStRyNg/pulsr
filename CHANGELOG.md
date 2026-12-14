# Android changelog

## 0.4.0-dev · Unreleased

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
