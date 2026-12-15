# EPOCH HEALTH for Android · Pulsr fork

**Android 12+ testing preview · 0.8.8-dev**. EPOCH HEALTH connects directly over Bluetooth without a login, subscription check or internet permission. This is an independent wellness app. It has no affiliation with WHOOP.

[Download from GitHub Actions](https://github.com/tHeStRyNg/pulsr/actions/workflows/android-ci.yml?query=branch%3Aandroid%2Fchannel-monitor-0.8.8) · [Phone test guide](docs/TESTING.md) · [Hardware evidence](docs/HARDWARE_COMPATIBILITY.md) · [Roadmap](ROADMAP.md)

**Updating from 0.5–0.8?** Use an APK signed by the same developer key. CI debug signatures can differ. If Android rejects the update, keep your existing app installed to preserve your local data.

For a fresh install, sign in to GitHub, open a successful EPOCH HEALTH run, download **EPOCH-HEALTH-debug**, extract the ZIP and install **EPOCH-HEALTH.apk**. Disconnect previous apps first. Keep earlier builds installed to preserve their journals. Look for **Device · 0.8.8** in the new app. In EPOCH HEALTH open **Device → Scan nearby**, grant Nearby devices and notification permissions, select your strap and return to **Home**.

**New in 0.8.8** · Device → BLE channel monitor shows delivered traffic, packet types, timing and Android link status. See [channel guide and optional nRF Connect comparison](docs/BLE_CHANNELS.md). No extra BLE commands or subscriptions.

**New in 0.8.7** (Android build 16, follows 8.0.6). Sleep now shows mean and range of sleeping minute pulse and an experimental overnight breathing estimate with seven-night history. Missing or noisy beat intervals leave the estimate blank. See [method and limitations](docs/DATA_MODEL.md#087-overnight-estimates). No new history transfer or verified oxygen readings.

**Sleep timeline.** Drag across 24h, 1h or 5m to inspect a local minute. The slider moves through the full day ending at local noon. Purple shows inferred sleep. Awake, REM, Light and Deep are empty placeholders.

**Heart rate.** Drag the Home chart to inspect BPM and local date and time. The 5m view shows individual seconds. The 1h and 24h views show 12-second and 288-second averages with interval start times. Tap Resume to follow new data.

**WHOOP steps research.** Health graphs changes in a candidate wrist counter from eligible private history records only. No live pedometer or verified daily counts yet. No phone steps. See [#43](https://github.com/tHeStRyNg/pulsr/issues/43).

**Overnight HRV.** Sleep and Health show experimental RMSSD from recorded beat intervals. Sleep shows how many five-minute windows passed. A dash means insufficient data. No sleep stage is assumed.

**Sleep debt.** Home shows the current Monday–Sunday balance by wake date. In Sleep, expand Show nightly changes to see what added to or reduced it. Missing nights stay blank. See [the calculation](docs/DATA_MODEL.md#806-weekly-sleep-debt).

**Screenshots.** Enable **Device → Privacy → Allow screenshots**, then open the screen to capture. Protection returns when the app pauses. Avoid sharing device identifiers or personal readings publicly.

**Bluetooth diagnostics.** Open Device → Bluetooth channels to inspect the current connection. The optional Check link size button requests Android MTU negotiation before a range check. Save a report while connected. No additional history request is required.

**Automatic estimates.** The Sleep tab estimates a night from saved wrist pulse on firmware 50.44.1.0. Keep recording with the phone nearby before bed, overnight and after waking. Missing data or unclear boundaries can leave the result blank. Manual entries and saved journal values no longer feed the dashboard.

**Dashboard.** Tap a dial for sleep and recovery trends or strain zones. Drag across the pulse chart to inspect saved phone readings over five minutes, an hour or a day. Tap Resume to follow new samples.

**Experimental history trial.** The separate, opt-in WHOOP 5 test may move the read cursor and interrupt other clients. It ends recording and disconnects. Read the [trial guide](docs/TESTING.md#08-history-trial) before considering it. Hardware behavior is unverified. This preview cannot automatically fill gaps.

**Daily strain.** Health → Daily strain combines saved phone sessions for the current local day. The estimate uses sleeping pulse and fixed reference parameters from Pulsr. Disconnected periods stay blank.

**Diagnostics.** Open **Device → Run analysis → Query range** for an optional strap storage check. Tap **Preview report → Save report** to review and save a text file with storage metadata, reconnection counts and 24-hour phone coverage. No automatic upload. [Testing steps](docs/TESTING.md#06-diagnostic-report).

**Background recording.** Selecting a strap starts a visible foreground service. Switch apps or lock the screen with Bluetooth on and the phone nearby. Check **Health → Saved heart rate → Overnight** for actual phone reception. Use **Device → Stop recording** to end collection. Android may terminate the process. Experimental records stay separate from daily scores.

<details>
<summary>Preview the Android dashboard with synthetic data</summary>

<img src="docs/android/epoch-health-08-demo.png" width="330" alt="EPOCH HEALTH demo with sleep, recovery and daily strain rings and a simulated five-minute heart rate chart">

<img src="docs/android/epoch-healthspan-demo.png" width="330" alt="EPOCH HEALTH Healthspan simulated orb and pace gauge">

Rendered on a simulated Android 15 screen. The demo uses synthetic heart rate and score data.

</details>

| Screen | What works in this preview |
|---|---|
| Home | Five-minute heart-rate chart, sleep, recovery and daily strain rings, calibration guidance and a separate synthetic demo |
| Health | Hourly history, RR coverage, sleeping pulse, daily reference zones and a live pulse-based stress proxy |
| Healthspan | Synthetic demo only. Bracelet data alone does not supply chronological age. |
| Sleep | Inferred overnight window, seven-night duration history and RR spread when quality permits |
| Device | BLE scanning, GATT inspection and optional manufacturer, model, firmware and battery reads |

One owner confirmed live heart rate on a WHOOP 5.0 with an inactive subscription using the earlier Pulsr Lab build. The owner reported that 0.2 stopped recording on app switch. The owner verified 0.4 app switching and observed range metadata on 0.5. The 0.6 reports show stream restorations. Version 0.8.1 needs a phone test. [Report redacted results](https://github.com/tHeStRyNg/pulsr/issues/24). Please omit addresses, screenshots, captures and personal readings.

The dashboard follows familiar wearable workflows, including the [WHOOP app overview](https://support.whoop.com/s/article/Navigating-the-WHOOP-Mobile-App?language=en_US). Scores follow [Pulsr formulas](docs/ALGORITHMS.md) with [preview limitations](docs/DATA_MODEL.md). Exact WHOOP scoring, sleep staging, automatic strap backfill, ECG, arrhythmia detection and automatic BP or SpO₂ are unavailable. The optional storage check sends only HELLO and GET_DATA_RANGE after confirmation. No firmware changes. The app stores a rolling seven-day phone recording history. All estimates are for wellness only. [Storage and deletion](docs/SECURITY.md) · [Feature map](docs/FEATURE_MAP.md).

## Original Pulsr for Apple platforms

The original [0xCodez/pulsr](https://github.com/0xCodez/pulsr) iOS and watchOS apps and [MIT license](LICENSE) are preserved. The features and installation instructions below apply to those apps.

---

<p align="center">
  <img src="iOS/Resources/Assets.xcassets/AppIcon.appiconset/icon-1024.png" width="128" alt="Pulsr icon">
</p>

<h1 align="center">Pulsr</h1>

<p align="center">
  <b>Recovery, Strain and Sleep coaching for the Apple Watch you already own.</b><br>
  Open source · no subscription · no extra hardware · your data never leaves your iPhone.
</p>

---

Pulsr turns the heart rate, HRV, sleep stages, respiratory rate and workouts your Apple Watch already records into daily scores you can act on — wrapped in an iOS 26 Liquid Glass interface.

<p align="center">
  <img src="docs/screenshots/app/today-dark.png" width="200" alt="Today, dark">
  <img src="docs/screenshots/app/today-light.png" width="200" alt="Today, light">
  <img src="docs/screenshots/app/recovery-dark.png" width="200" alt="Recovery">
  <img src="docs/screenshots/app/trends-dark.png" width="200" alt="Trends">
  <img src="docs/screenshots/app/watch-recovery.png" width="150" alt="Apple Watch">
</p>

The recovery orb is a Metal shader: ribbons of light inside a glowing volume that beats at a resting heart rhythm and changes colour with your recovery zone. The design prototype lives in [`docs/design/pulsr-iris.html`](docs/design/pulsr-iris.html).

## Features

| | |
|---|---|
| **Recovery orb** | A living, beating orb whose colour follows your recovery zone, in light and dark mode. |
| **Recovery** 0–100 % | Overnight HRV, resting heart rate, respiratory rate and sleep, compared with *your own* 30-day baseline. Green / yellow / red, with a strain target for the day. |
| **Strain** 0–21 | Cardiovascular load from minute-by-minute heart rate (Banister TRIMP), heart-rate zones, strength time, steps, per-workout strain. |
| **Sleep** | Sleep need for tonight (goal + yesterday's strain + sleep debt), performance, consistency, efficiency, restorative sleep, stage hypnogram, recommended bedtime. |
| **Stress Monitor** | 0–3 stress estimate through the day from heart rate relative to your resting baseline. |
| **Health Monitor** | HRV, RHR, respiratory rate, blood oxygen and wrist temperature vs. your personal normal range. |
| **Healthspan / Body Age** | An estimate from VO₂ max, RHR, HRV, sleep and activity, with what moves it up or down. |
| **Journal & Recovery Impact** | Log daily behaviors (alcohol, late caffeine, reading in bed, sauna…) and see how each one changes your next-day recovery. |
| **Coach** | Ask questions about your data. Runs on Apple's **on-device** model (Apple Intelligence) — no API key, nothing sent to a server. Offline fallback on other devices. |
| **Apple Watch app** | Recovery, Strain and Sleep at a glance on your wrist. |
| **Trends** | 7 / 30-day Strain & Recovery, HRV, RHR and sleep charts. |
| **Demo mode** | Realistic synthetic data so you can try everything in the Simulator or without a watch. |

## How it works with your Apple Watch

There is nothing to pair. The watch writes its measurements to Apple Health; Pulsr asks for **read-only** access and calculates everything locally. Wear the watch to bed (with Sleep Focus / a sleep schedule) to get Recovery and Sleep scores. Scores improve over the first 7 nights while Pulsr learns your baseline.

## Install it on your own iPhone

Pulsr is not on the App Store — you build it yourself with Xcode. It takes about 10 minutes.

**You need:** a Mac with **Xcode 26+** (free, Mac App Store) · iPhone on **iOS 26+** · Apple Watch on **watchOS 26+** · an Apple ID (a free one works).

1. Clone the repo
   ```bash
   git clone https://github.com/0xCodez/pulsr.git && cd pulsr
   ```
2. Set your signing identity
   ```bash
   cp Config/Local.xcconfig.example Config/Local.xcconfig
   ```
   Edit `Config/Local.xcconfig`: set `BUNDLE_ID_PREFIX` to something unique (e.g. `com.yourname`) and `DEVELOPMENT_TEAM` to your Team ID (Xcode → Settings → Accounts → your Apple ID).
3. Open `Pulsr.xcodeproj`, connect your iPhone, pick it as the run destination and press **Run** (⌘R).
4. On the iPhone: enable **Settings → Privacy & Security → Developer Mode**, and trust your developer certificate in **Settings → General → VPN & Device Management**. Do the same Developer Mode step on the watch (Settings → Privacy & Security on the watch).
5. Open Pulsr → **Connect Apple Health** → allow all categories.

The watch app installs automatically alongside the iPhone app (or from the Watch app on your iPhone → *Available Apps*).

> **Free Apple ID:** apps signed with a free account expire after 7 days — just press Run in Xcode again. A paid Apple Developer account ($99/yr) extends this to a year.

## Project layout

```
Shared/        Models, ScoreEngine (all formulas), HealthKit + demo data sources, theme, orb
iOS/           SwiftUI app — Today, details, Trends, Journal, Coach, Settings; Shaders/Orb.metal
Watch/         watchOS app
docs/          ALGORITHMS.md — every formula explained; design/ prototypes; screenshots/
project.yml    XcodeGen spec (the .xcodeproj is generated from it and committed)
```

Run with the `-demo` launch argument to see demo data in the Simulator.

If you add or move files, regenerate the project with [XcodeGen](https://github.com/yonaskolb/XcodeGen): `brew install xcodegen && xcodegen`.

## Privacy

- Read-only HealthKit access; Pulsr never writes to Apple Health.
- No accounts, analytics, trackers or network calls.
- The Coach uses Apple's on-device Foundation Models framework.
- Journal answers are stored in a local file on your iPhone.

## Roadmap

- [ ] Watch complications and iPhone widgets
- [ ] Menstrual cycle phase insights (HealthKit cycle data)
- [ ] Guided breathing when stress is high
- [ ] CSV export
- [ ] Localization (Русский first)
- [ ] Recovery-guided training plans

Contributions welcome — open an issue or a pull request.

## Disclaimer

Pulsr is a wellness project, **not a medical device**, and does not diagnose, treat or prevent any condition. Scores are estimates. Pulsr is an independent open-source project and is not affiliated with or endorsed by Apple or any wearable company.

## License

[MIT](LICENSE)
