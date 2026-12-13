# Compatibility matrix

| Capability | Implementation | Verification |
|---|---|---|
| Android 12+ BLE central, scan, GATT inventory | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED |
| Optional device info and battery reads | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED |
| Standard 180D notifications and RR decode | IMPLEMENTED | HARDWARE_VALIDATION_REQUIRED |
| WHOOP 5.0 inactive subscription on stock firmware | IN_PROGRESS | HARDWARE_VALIDATION_REQUIRED |
| Vendor protocol, offline history and timestamp sync | PLANNED | BLOCKED |
| Motion, overnight stages, respiration, SpO₂ and temperature | PLANNED | BLOCKED |

No verified model / firmware combination yet. No claims about 4, MG or other families. Experimental discovery can also list generic peripherals. Only test a device you own. Follow [the gate](TESTING.md) and record redacted outcomes against exact app version, OS and firmware before promoting a row.
