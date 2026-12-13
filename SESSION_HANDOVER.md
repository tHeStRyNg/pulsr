# Android handover · 2026-12-13

Branch android/diagnostics on tHeStRyNg/pulsr. f57cc64 established Gradle and CI, 7e5f056 added diagnostics, 0f3a064 fixed SDK setup and permission test compilation, ccf4906 added API 33 callback handling and launcher and backup resources.

Clean local build on WSL2 with JDK 17 passed 81 tasks, three JVM tests, lint (seven version warnings), APK and test APK assembly, and debug signature verification. The manifest contains scan and connect permissions without internet or location. Instrumentation compiled only. Initial CI failed on the retired tools package. [Corrected CI](https://github.com/tHeStRyNg/pulsr/actions/runs/49146309613) passed. Check [branch runs](https://github.com/tHeStRyNg/pulsr/actions/workflows/android-ci.yml?query=branch%3Aandroid%2Fdiagnostics) for the current artifact and reports.

From ~/repos/pulsr use docs/TESTING.md. This session used temporary JDK and SDK under /tmp/sdk. Set JAVA_HOME, PATH and ANDROID_HOME if starting a fresh shell. Local output is android/app/build/outputs/apk/debug/app-debug.apk. Use gh run list -R tHeStRyNg/pulsr --branch android/diagnostics for remote status.

One owner reported successful Android installation, WHOOP 5.0 discovery, connection and live BPM after about five seconds. The owner previously reported an inactive subscription. Keep #1 open for service inventory, optional RR, permission handling and reconnect checks. See docs/HARDWARE_COMPATIBILITY.md. No proprietary writes authorized. Continue #2 with synthetic replay tests and a lossless repository, and #3 with independent Swift fixtures. No deployment, merge or release.

## EPOCH Health 0.2 · current

b9ffefc implements estimates and sample aggregation. 7bb66e7 adds EPOCH Health, Journal, Health, Home and Device screens. Local lint passed with eight warnings. Nine JVM tests passed including two API 35 Robolectric tests for navigation, demo separation and journal recreation and deletion. No new phone test. Local signed APK copy is android/EPOCH-Health.apk. GitHub produces EPOCH-Health-debug. Tests need Maven access on a fresh machine. See docs/TESTING.md. Next test EPOCH Health with Pulsr Lab disconnected. Check first HR, chart, session minutes and optional RR. Prior owner evidence is for the earlier build. Review journal storage before long-term use. No release or merge.

## EPOCH Health 0.4 · current

2917b02 service and local recorder, ac0cd4a isolated R18 parser, 1b37d74 Healthspan and monitors. Code on android/diagnostics in PR #8. Twenty local JVM tests passed after isolating the fixture database from the application startup database. Lint passed with five local KTX suggestions. Both APKs compiled, debug signature verified. Simulated API 35 screenshot in docs/android. No physical validation on 0.4. Latest local copy android/EPOCH-Health.apk.

Owner requested GitHub issue tracking. #1 closed manually verified, remaining checks in #17. See docs/TESTING.md for the foreground service and overnight procedure. Ask for redacted results only. After owner reports, update #9 with exact coverage and follow-up gaps. No cloud auth, proprietary commands, deployment, merge or stable release.
