# Third-party register

Inspected Git trees and GitHub metadata on 2026-12-13. Research only, no imported code or dependencies. Last push is a snapshot signal, not an assurance of support.

| Project | Last push / status | Inspected paths | Rights |
|---|---|---|---|
| [doIIarplus/noop](https://github.com/doIIarplus/noop/tree/734d395) | June 9 2026, unarchived | LICENSE, README, docs/PROTOCOL.md, Packages | PolyForm Noncommercial 1.0.0, exclude |
| [muftiarfan/noop](https://github.com/muftiarfan/noop/tree/7be90e0) | June 7 2026, unarchived | docs/PROTOCOL.md, Android WhoopBleClient and DeviceFamily | No root license found, related snapshot is not independent corroboration |
| [Sivasai2207](https://github.com/Sivasai2207/WHOOP-Reverse-Engineering-5.0/tree/5ee4141) | February 13 2026, unarchived | README and Android WhoopBleManager.kt | No root license found, educational language insufficient |
| [b-nnett/goose](https://github.com/b-nnett/goose/tree/ba9ae02) | June 2 2026, archived alpha | GooseSwift BLE client, Rust/core/src and tests | No root license found |

Pulsr contributors retain MIT under the root LICENSE. Direct Android dependencies and build tooling follow.

| Component | Version | License / scope |
|---|---|---|
| Gradle wrapper, Android Gradle Plugin | 8.13, 8.13.2 | Apache-2.0 build |
| Kotlin Android and Compose compiler, stdlib | 2.2.21 | Apache-2.0 |
| AndroidX Compose BOM / Material 3, activity-compose, lifecycle-runtime-compose | 2025.10.01, 1.11.0, 2.9.4 | Apache-2.0 |
| Kotlinx coroutines | AndroidX transitive | Apache-2.0 |
| AndroidX runner | 1.7.0 | Apache-2.0 test |
| JUnit | 4.13.2 | EPL-1.0 test |
| Android SDK 36, build tools 35.0.0 | build environment | Android SDK terms |

Before release review resolved transitives and bundle required notices. Use ./gradlew :app:dependencies --configuration debugRuntimeClasspath to inspect the runtime tree.

EPOCH Health 0.2 adds test-only Robolectric 4.16 (MIT) and AndroidX Compose ui-test-junit4 (Apache-2.0, existing BOM). They run navigation and journal lifecycle tests on simulated API 35. No WHOOP assets or libraries are bundled.

Research references for #10 only. [ryanbr/noop at 2a1de76](https://github.com/ryanbr/noop/tree/2a1de76) uses PolyForm Noncommercial 1.0.0. Reviewed published transport and sensor field descriptions only. [Sophonbot0/whoop-vault](https://github.com/Sophonbot0/whoop-vault/tree/bd43855) is an MIT research lead with unverified hardware claims. Neither contributed code or a dependency. No proprietary WHOOP software, data or assets were included.

OpenStrap/protocol 0a7160d and OpenStrap/edge 415e32b (AGPL v3). Research references only for motion counter field and limitations. No source included or dependency added. See WHOOP5_PROTOCOL.md.

[LeonardSEO/wearable5.0](https://github.com/LeonardSEO/wearable5.0) a43505f and [vmenon04/tether](https://github.com/vmenon04/tether) PR 59 are MIT-licensed research references for #48. OpenStrap remains a research reference only. No code, fixtures or dependencies imported.

0.8.7 · #50 independent Kotlin implementation informed by LeonardSEO/wearable5.0 a43505f (MIT). R18 field interpretations informed by the schema and OpenStrap/protocol 0a7160d (AGPL v3). No external code or capture imported.
