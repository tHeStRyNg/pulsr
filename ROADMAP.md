# Android backlog

[GitHub issues](https://github.com/tHeStRyNg/pulsr/issues) track acceptance. Use PLANNED, IN_PROGRESS, IMPLEMENTED, CI_VALIDATED, HARDWARE_VALIDATION_REQUIRED, HARDWARE_VALIDATED, ACCEPTED or BLOCKED.

| Milestone / issue | Implementation | Verification | Exit gate |
|---|---|---|---|
| 0 discovery #1 | IMPLEMENTED | IN_PROGRESS | Document baseline, licenses, firmware unknowns and decisions |
| 1 foundation #1 | IMPLEMENTED | IN_PROGRESS | Clean debug build, reports, signed artifact and offline launch |
| 2 discovery, connection and BPM #1 (closed, manually verified) | IMPLEMENTED | HARDWARE_VALIDATED | One owner report, see docs/HARDWARE_COMPATIBILITY.md |
| 2 remaining diagnostics #17 | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED | Follow docs/TESTING.md on owned strap, record discovery, service inventory, permission failures and reconnect |
| 3 acquisition #2 | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED | Validate HR and optional RR, replay rejection, timestamps, Room restart durability and live chart after M2 |
| 4 scoring #3 | IN_PROGRESS | IN_PROGRESS | Match Swift fixtures for baseline, recovery, strain, zones, sleep, stress, body age and journal impact, including missing data |
| 5 resilience #4 | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED | Verify foreground notification, radio interruption, restart, backoff and overnight battery after M3 |
| 6 advanced sensors #5 | IN_PROGRESS | BLOCKED | Establish firmware evidence and safe access per sensor before decoding history |
| 7 experience #6 | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED | After M3–4 test dashboards, orb fallback, journal, coach, trends and accessibility |
| 8 release #7 | PLANNED | BLOCKED | Hardware acceptance, license review, signing, reproducibility checks and explicit release approval |

EPOCH Health 0.2 includes a foreground trace, session strain, manual morning estimates, local journal and seven-day view. Remaining work includes automated overnight inputs, durable BLE history, reconnect, background acquisition, full Swift cross-checks, stress and body age, richer coaching, behavior impact and accessibility review. Exact proprietary WHOOP scores and feature parity have no verified implementation.

## Current focus · 0.4

[Feature map](docs/FEATURE_MAP.md) covers #9–23. Phone-side persistence uses native SQLite pending further review in #2. Prioritize #9 owner background acceptance, #17 remaining device checks and #10 safe strap history research. Experimental Healthspan, stress, private cycle dates and reminders need independent phone testing. Keep medical screening and unauthorized history operations blocked.

## Unreleased · Offline history audit (#29, #30)

Owner screenshots confirm 0.5 range metadata on 50.44.1.0 and gaps in phone reception. See docs/STORAGE_PROBE.md for the local aggregate analyzer and tests. Three synthetic tests passed. Physical extraction remains BLOCKED. No payloads received or transfer commands added. Track hardware checks in #24–26 and distribution in #31.

## 0.6.0-dev

- IMPLEMENTED · Diagnostic export and retry timing (#24, #25, #31).
- HARDWARE_VALIDATION_REQUIRED · Check in-place upgrade, picker save, two range snapshots, screen-off walk-away recovery, battery and connection stability. See docs/TESTING.md.
- BLOCKED · History transfer (#29). No batch requests or acknowledgements in this build.

## Resume order after the overnight test

1. Review #24–26 and #31 against the exports using SESSION_HANDOVER.md. Keep absent evidence open.
2. Continue independent RR quality and SDNN work (#27), Swift parity (#3), sleep and Healthspan calibration (#28). Preserve missing values and distinguish journal entries from measured sleep.
3. Track offline sync under #10, #29 and #30. Require verified device timestamps, duplicate handling and reconciliation before filling phone gaps.
4. Continue Healthspan age and pace trends, health alerts, stress, recovery, strain, coaching, VO₂ max, zones and cycle insights under the experience milestone. Gate SpO₂, temperature, blood pressure, ECG and rhythm features on separate hardware and validation evidence. No assumption of MG capabilities on WHOOP 5.0.

- 0.6 field review · IN_PROGRESS (#24–27, #31). Export and retry restoration observed. Distinguish stale range snapshots and measure deliberate disconnect duration before assessing offline growth.

## 0.7 daily preview

IMPLEMENTED · Daily phone strain and zones (#3), snapshot age and GATT downtime (#24–25). HARDWARE_VALIDATION_REQUIRED · Reopen, reconnect and compare under docs/TESTING.md. BLOCKED · Wrist history transfer (#29), including any automatic request. Separate approval and safe stop evidence pending.

## 0.8 hardware preview

- IMPLEMENTED · Home dials and detail sheets, saved pulse graph (#6), one-request history trial (#29), candidate quarantine and time comparison (#30).
- HARDWARE_VALIDATION_REQUIRED · Check firmware, markers, archive and resume via docs/TESTING.md. Record only sanitized findings.
- BLOCKED · Automatic wrist sync (#10). Need validated timestamps, source identity, replay handling and separately approved retention behavior before production import.

## 0.8.1 sensor-only UI

IMPLEMENTED · Version label, automatic overnight detection and sleep view, RR quality gates and no entry forms. HARDWARE_VALIDATION_REQUIRED · Check quiet wake, interrupted sleep and true overnight coverage on 50.44.1.0 (#11, #27). BLOCKED · Verified device-side sleep and offline backfill require history evidence (#29). Journal-dependent features and manual profile setup are retired from the current UI.

## Post-trial review

- HARDWARE_VALIDATED · Command response only (#29). No physical history payload.
- BLOCKED · Automatic backfill (#10) and physical replay validation (#30). No further trial approved.
- HARDWARE_VALIDATION_REQUIRED · Overnight detection (#11), database continuity (#31). Next diagnostics should separate channel setup time, response latency, stream bytes and completed nights without exporting personal data.

## 0.8.2 · #24 and #29

IMPLEMENTED · Current-link GATT inventory and counters, optional MTU check. HARDWARE_VALIDATION_REQUIRED · Compare two report snapshots before disconnect. BLOCKED · No prior history payload available for analysis. Do not infer the cause of the timeout from a packet size alone.

- HARDWARE_VALIDATED · #11 closed for one owner-confirmed automatic sleep detection. Broader accuracy and morning review remain open in #38.

- 0.8.3 · #38 · IMPLEMENTED temporary screenshot controls. HARDWARE_VALIDATION_REQUIRED on the owner phone.

- 0.8.4 · #41 · IMPLEMENTED rolling debt display. Verify nightly changes and partial coverage on the phone.

- #27 Overnight RMSSD display IMPLEMENTED · HARDWARE_VALIDATION_REQUIRED for coverage and agreement on phone.

#43 · Wrist motion chart IMPLEMENTED. Verified step counts BLOCKED on acquisition and controlled validation.

- 8.0.6 · #41 · IMPLEMENTED Monday–Sunday debt. Awaiting phone verification.

- #45 · IMPLEMENTED selected BPM with local timestamp. Phone verification pending.

- #46 · IMPLEMENTED interactive sleep timeline. Stage classification remains BLOCKED.

- #48 · IMPLEMENTED research map. PLANNED offline differential tests. Hardware history still BLOCKED.

- #50 · IMPLEMENTED overnight breathing display and pulse summaries. HARDWARE_VALIDATION_REQUIRED.
- #48 · IMPLEMENTED private archive signal preview. BLOCKED on real records for validation.

- #52 · IMPLEMENTED passive channel monitor. HARDWARE_VALIDATION_REQUIRED for callback timing, report and platform encryption status.

## 0.9.0 · SYNC-09 (#29)

IMPLEMENTATION IN PROGRESS. Separate user authorization for one manual 96 → 22 hardware feasibility trial; await CI + owner-installed, matching-signed APK. No ACK, trim, clock, firmware or mode-exit commands. History retrieval, full backfill and production import remain BLOCKED until actual type-47 record frames and cursor safety are verified on 50.44.1.0.
