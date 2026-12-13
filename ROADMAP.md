# Android backlog

[GitHub issues](https://github.com/tHeStRyNg/pulsr/issues) track acceptance. Use PLANNED, IN_PROGRESS, IMPLEMENTED, CI_VALIDATED, HARDWARE_VALIDATION_REQUIRED, HARDWARE_VALIDATED, ACCEPTED or BLOCKED.

| Milestone / issue | Implementation | Verification | Exit gate |
|---|---|---|---|
| 0 discovery #1 | IMPLEMENTED | IN_PROGRESS | Document baseline, licenses, firmware unknowns and decisions |
| 1 foundation #1 | IMPLEMENTED | IN_PROGRESS | Clean debug build, reports, signed artifact and offline launch |
| 2 discovery, connection and BPM #1 | IMPLEMENTED | HARDWARE_VALIDATED | One owner report, see docs/HARDWARE_COMPATIBILITY.md |
| 2 remaining diagnostics #1 | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED | Follow docs/TESTING.md on owned strap, record discovery, service inventory, permission failures and reconnect |
| 3 acquisition #2 | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED | Validate HR and optional RR, replay rejection, timestamps, Room restart durability and live chart after M2 |
| 4 scoring #3 | IN_PROGRESS | IN_PROGRESS | Match Swift fixtures for baseline, recovery, strain, zones, sleep, stress, body age and journal impact, including missing data |
| 5 resilience #4 | PLANNED | PLANNED | Verify foreground notification, radio interruption, restart, backoff and overnight battery after M3 |
| 6 advanced sensors #5 | PLANNED | BLOCKED | Establish firmware evidence and safe access per sensor before decoding history |
| 7 experience #6 | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED | After M3–4 test dashboards, orb fallback, journal, coach, trends and accessibility |
| 8 release #7 | PLANNED | BLOCKED | Hardware acceptance, license review, signing, reproducibility checks and explicit release approval |

EPOCH Health 0.2 includes a foreground trace, session strain, manual morning estimates, local journal and seven-day view. Remaining work includes automated overnight inputs, durable BLE history, reconnect, background acquisition, full Swift cross-checks, stress and body age, richer coaching, behavior impact and accessibility review. Exact proprietary WHOOP scores and feature parity have no verified implementation.
