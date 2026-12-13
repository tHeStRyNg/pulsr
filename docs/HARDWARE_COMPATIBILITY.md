# Compatibility matrix

| Capability | Implementation | Verification |
|---|---|---|
| WHOOP 5.0 discovery and connection on one phone | IMPLEMENTED | HARDWARE_VALIDATED |
| GATT inventory display | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED |
| Optional device info and battery reads | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED |
| Standard 180D live BPM display on one strap | IMPLEMENTED | HARDWARE_VALIDATED |
| RR interval display | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED |
| Repeatability across firmware and bonding states | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED |
| Vendor protocol, offline history and timestamp sync | PLANNED | BLOCKED |
| Motion, overnight stages, respiration, SpO₂ and temperature | PLANNED | BLOCKED |

## Owner report · issue #1

One owner reported successful Android installation, WHOOP 5.0 discovery, connection and live BPM after about five seconds. The owner previously reported an inactive subscription. Timing is approximate. Android version, exact build, firmware, prior bonding and internet state were not recorded. This confirms display only. Accuracy, continuous reception and reconnect remain untested.

No verified firmware version yet. No claims about 4, MG or other families. Experimental discovery can also list generic peripherals. Only test a device you own. Follow [the gate](TESTING.md) and record redacted outcomes against exact app version, OS and firmware before promoting a row.

## EPOCH Health 0.2

The owner report applies to Pulsr Lab 0.1. EPOCH Health shares the standard BLE path but uses a separate package and new screens. New build verification is HARDWARE_VALIDATION_REQUIRED for BLE, chart continuity, session aggregation and side-by-side installation.
