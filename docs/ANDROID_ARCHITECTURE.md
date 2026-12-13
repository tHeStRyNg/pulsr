# Android architecture decisions

## Baseline audit

The public fork and upstream each exposed only main at 4341fde on inspection. The fork is origin, 0xCodez/pulsr is upstream. GitHub HTTPS credentials grant push and workflow access. No Android tree, workflow or external package lock was present. MIT copyright 2026 Pulsr contributors remains intact.

The Xcode project and project.yml define the Apple apps. Shared/Models.swift separates raw days from scores. HealthKitSource reads samples and selects sleep sessions, DemoSource generates examples, MetricsStore coordinates loading and rescoring, ScoreEngine is Foundation logic and Insights turns scores into text. Watch has its own SwiftUI entry. iOS/Views covers onboarding, today, charts, journal, settings, details and coach with conditional FoundationModels. Theme, HaloOrb, Orb.metal and the two HTML designs in docs/design inform future rendering. Android currently uses a Canvas halo for BPM only.

## Decisions

- One Gradle application avoids empty modules. MainActivity is the Compose and permission boundary. Radio owns scan sessions, GATT operation sequencing, deadlines and callback identity. Heart.kt contains the Android-free parser and observation contract. StateFlow exposes only the latest value. Split transport from a vendor decoder when verified packets justify it.
- Android 12 minimum keeps Nearby devices permissions uniform and avoids legacy location access. Android 13+ uses callback values and the modern descriptor API. Android 12 copies mutable callback bytes. Compatible pinned JDK 17, Gradle 8.13, AGP 8.13.2 and Kotlin 2.2.21 avoid adopting multiple major build migrations at once. See [AGP compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes) and [permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions).
- Only the visible activity collects. Rotation or backgrounding ends a session. No persistence or service until the first hardware gate. M3 will add a lossless event path into Room before analytics. Latest-value Flow conflates updates and must never be used as a recording stream.
- Keep scoring in a pure Kotlin library with no UI, SDK or transport types. Swift source resolves ambiguities in ALGORITHMS.md. Verify fixtures across both implementations before showing results. HRV is mandatory for recovery even when other weights are available. Use previous 30 days, seven prior HRV nights and four-night prior shrinkage. Test gap boundaries at 10 and 11 minutes, sleep day rollover, workouts and missing values.
- Future explicit sources include Health Connect and vendor-specific BLE. Demo is presentation-only in this build. Deferred work can use WorkManager. Continuous BLE requires a user-started connected-device foreground service and visible notification.

## EPOCH Health 0.2 changes

The launcher and CI package are branded EPOCH Health. The independent application ID org.epochhealth.preview permits side-by-side testing with Pulsr Lab without inheriting Bluetooth grants or relying on matching debug signatures. The source namespace stays org.pulsr. The existing radio callback also supplies an in-memory Session aggregator. Epoch.kt provides four Compose tabs, vector icons, animated rings and a live trace. Journal.kt uses private preferences for small user-entered records only. Historical BLE storage in Room is separate future work. Scores.kt is Android-free. See DATA_MODEL.md for deliberate preview differences. No claim of numerical equivalence to commercial algorithms.

## EPOCH Health 0.3–0.4

The owner confirmed 0.2 stopped recording on task switch. MainActivity.onStop now stops only scanning. EpochApp owns one Radio, one local database worker and a pending user selection. Tapping a device starts a non-exported [connected-device foreground service](https://developer.android.com/develop/background-work/services/fgs/service-types) while visible. Only after promotion does the service start GATT. A private notification offers a Stop action. UI recreation observes the same process objects. GATT errors, timeouts or 90 seconds of silence dispose the link, keep session aggregates, and retry the original device after 2, 4, 8, 16, 32 then 60 seconds. Valid readings reset the backoff. Ten seconds without readings clears live BPM. A rejected sample clears BPM immediately.

Android can [terminate BLE process state](https://developer.android.com/develop/connectivity/bluetooth/ble/background). START_NOT_STICKY is intentional. After a force stop, process loss or reboot, start a new recording. No automatic scanning for replacements. Screen-off stability and power remain hardware gates. The dedicated package org.epochhealth.recorder can coexist with the differently signed org.epochhealth.preview. Journal data stays in the old install. The launcher is EPOCH Health. Check Device · 0.4 to distinguish versions.
