# Stock firmware feasibility · 2026-12-13

One owner reported successful Android installation, WHOOP 5.0 discovery, connection and live BPM after about five seconds. The owner previously reported an inactive subscription. A working independent overnight tracker is still an open question. No Pulsr physical captures or validated firmware versions exist. See [register](THIRD_PARTY_LICENSES.md) for pinned sources. Code inspection demonstrates implementation only. All hardware outcomes below are community reports.

| Topic | NOOP and muftiarfan snapshot | Sivasai2207 | Goose | Pulsr decision |
|---|---|---|---|---|
| Discovery | Family-specific BLE clients, 4 and 5/MG | Android scanner knows older 6108 and newer fd4b | CoreBluetooth 5 only | Unfiltered connectable results, optional name or service hint. Neither proves generation |
| Bonding | doIIarplus reports one encrypted bond and possible standard HR without it | Reports unsubscribed BLE HR | Custom session and sync code | No explicit bonding, no assumptions about pairing or prior setup |
| Services | DeviceFamily maps 6108 vs fd4b | WhoopBleManager includes standard 2A37 | GooseBLEClient and Rust commands target fd4b | Inventory only for vendor UUIDs |
| Framing | PROTOCOL documents distinct generations | README describes AA, length, CRC8 and CRC32 | Rust protocol.rs checks CRC16 for newer header | Do not apply legacy parser to 5 |
| Live HR and RR | Live 5 HR reported by doIIarplus | Reports HRS and buffered RR for RMSSD | Sensor packet code and derived metrics | Optional standard HR and RR, no HRV claim |
| History and time | 4 history does not establish 5 parity | Live evidence insufficient for history | historical_sync.rs and timestamp seconds/subseconds fields | Need firmware-specific evidence for clock epoch, drift, ordering and sync side effects |
| Motion and sleep | Deeper 5 metrics experimental | No reliable staging evidence | RawMotionK10/K21, step and sleep validation code | Motion research only. Local sleep inference is distinct from strap stages |
| Battery, model, firmware | Custom commands documented | No portable version matrix | Status and command handling | Optional standard reads only. No version allowlist |
| Respiration, SpO₂, temperature | No established calibrated 5 path for this target | Respiration estimate from RR variability | Derived feature work does not establish calibrated observations | All unavailable |
| Account | Both describe offline use | Explicit inactive subscription claim | Local-first alpha | No login in Pulsr. No guarantee of fresh activation or operation on any particular firmware |

## Diagnostic contract

Read advertised name and service hints. Community mapping for 5/MG gives service fd4b0001-cce1-4033-93ce-002d5875f58a, command suffix 0002 and notification suffixes 0003/0004/0005/0007 in the first UUID group. The reported 5 envelope includes a format byte, CRC16-Modbus header check and CRC32 payload check. No vendor writes, handshake, history acknowledgement, clock setting or firmware path is implemented.

After discovery, serialize readable 180A manufacturer 2A29, model 2A24, firmware 2A26 and 180F battery 2A19. Enable notifications only for 180D / 2A37 via standard 2902 CCCD. This descriptor write changes notification state. Android can request security on protected attributes. Stop on unexpected prompts.

Interpret flags, unsigned 8/16-bit BPM, contact support/status, optional energy field and little-endian RR values in 1/1024 seconds. See [Bluetooth SIG Heart Rate Service](https://www.bluetooth.com/specifications/specs/heart-rate-service-1-0/). No standard sample time or sequence number. No HR service may mean disabled broadcasting, firmware differences or restricted access. It does not establish subscription enforcement.

## History evidence · EPOCH Health 0.4

The [Goose hardware report](https://github.com/b-nnett/goose/issues/24) describes type 47 arriving over the custom history channel during a requested transfer. [Community transport notes](https://github.com/ryanbr/noop/blob/2a1de76/docs/PROTOCOL_TRANSPORT.md) describe a risk that accepting a history chunk can advance a trim boundary. No acknowledgements, range queries, proprietary subscriptions, clock commands or transfers have been authorized or implemented. A standard live heart rate notification cannot supply missing overnight records.

The isolated Kotlin Historical.kt reader checks a complete format-1 envelope, both checksums, type, layout, timestamp window, HR and RR boundaries using the [reported R18 layout](https://github.com/ryanbr/noop/blob/2a1de76/docs/PROTOCOL_SENSORS.md). It keeps RR words and uncertain quality flags as raw candidates. Synthetic tests only. It is disconnected from production BLE and scoring. Firmware-specific authentication, reassembly, ring wrap, cursor semantics, validation, duplicate reconciliation and preservation of unknown records remain open in #10. No on-device retention duration is assumed.

## Optional account import · #23

The [developer introduction](https://developer.whoop.com/docs/introduction), [API reference](https://developer.whoop.com/api) and [OAuth guide](https://developer.whoop.com/docs/developing/oauth/) describe an account API. Read scopes expose authorized recovery, cycles, workouts, sleep, profile and body measurements. Trusted partner credentials are a separate flow. The pages do not establish access for an expired account, direct BLE history retrieval or access to all app-only insights. This APK has no OAuth client, API secrets or internet permission. Future imports must be optional and segregated by source.

## 0.7 sync review

[NOOP transport](https://github.com/ryanbr/noop/blob/2a1de7609843b095505274ad6fc811757210be80/docs/PROTOCOL_TRANSPORT.md) describes history as a framed stream separate from command responses. An end token can advance retention on acknowledgement. Unacknowledged data may recur and a completion event cannot establish durable coverage. [Android client](https://github.com/ryanbr/noop/tree/2a1de7609843b095505274ad6fc811757210be80/android/app/src/main/java/com/noop/ble) separates queue ownership and connection generations. [A reported WHOOP 5 timeout](https://github.com/ryanbr/noop/issues/2843) illustrates why firmware support needs testing. [Goose](https://github.com/b-nnett/goose) is an archived Swift and Rust implementation. No code imported. These sources do not establish interruption safety on 50.44.1.0.

A first trial would require separate approval, one explicitly selected connection, one request, no retries, no acknowledgement and no cursor or clock commands. Confirm a safe disconnect path first. Limit phone intake to the first chunk, 64 KiB or 15 seconds, whichever comes first. Stop on errors, unknown framing or storage failure. Those limits constrain the phone only. Compare range before and after by manual opt-in. Quarantine any candidates until independently checking timestamps and HR against a connected window. Do not enable automatic replay based on a successful metadata check.

## 0.8 bounded trial · supersedes the earlier approval status

The owner approved one manual attempt, limited to one chunk, 65,536 bytes of app intake or 15 seconds from setup. The trial requires selected firmware 50.44.1.0, a completed manual range and successful response cleanup. Notify descriptors 0003/4/5/7 under fd4b are enabled sequentially. A private reservation is committed before issuing a single fixed command 22 with body 00 on 0002. No automatic history retries. See [community command definitions](https://github.com/ryanbr/noop/blob/2a1de7609843b095505274ad6fc811757210be80/android/app/src/main/java/com/noop/protocol/Enums.kt) and [transport observations](https://github.com/ryanbr/noop/blob/2a1de7609843b095505274ad6fc811757210be80/docs/PROTOCOL_TRANSPORT.md). Independent implementation, no imported source or assets.

The phone keeps per-characteristic partial frames, checks format and CRC, recognizes metadata 49/56 and stops at the first END or COMPLETE. It closes GATT on error, cancellation or limits. The published disconnect behavior is community evidence. Android scheduling, radio buffers and strap behavior cannot guarantee a physical stop at an exact byte or time boundary. Cursor movement, replay and compatibility remain unverified. A pause or failure does not authorize repeating the request. No command 23, trim, pointer, clock or firmware operations.

Only valid framed type 47 records following START enter the private sample. Layout 18 candidates from the preceding seven days through 15 seconds ahead are screened for time and BPM plausibility. The preview collapses identical candidates and excludes ambiguous indices and seconds. Matching phone receipt times are a heuristic across all local sessions. No trusted identity or clock equivalence. No candidate enters the production observation database. Automatic sync remains blocked on physical validation, reliable durable storage and separate authorization.

## 0.8.2 Android link observations

EPOCH uses BLE GATT. Android delivers characteristic values directly to this app. No IP listener or cloud host is involved in this path. The community [Android client](https://github.com/ryanbr/noop/blob/2a1de7609843b095505274ad6fc811757210be80/android/app/src/main/java/com/noop/ble/WhoopBleClient.kt) requests a larger MTU. The 0.8.1 export did not record the negotiated value. Twenty received bytes fit a single command response at many MTUs and cannot identify the negotiated limit. Android documents platform-specific behavior for [requestMtu](https://developer.android.com/reference/android/bluetooth/BluetoothGatt#requestMtu(int)).

Observe only the current link and fixed UUID suffixes. 2A37 is the standard HR measurement. Under the WHOOP service, 0002 is command write, 0003 is the response channel and 0004, 0005 and 0007 are candidate notification channels. A CCCD indicates descriptor presence, not active subscription. A zero notification count on a write channel is normal. No channel is newly subscribed by the link check. Requested size and callback outcome differ. A ten-second timeout ends the link to avoid overlap with range commands. GATT callbacks do not expose all radio traffic. No extra sensor data is acquired by this change.

Timing is a separate hypothesis. The [NOOP Android client](https://github.com/ryanbr/noop/blob/2a1de7609843b095505274ad6fc811757210be80/android/app/src/main/java/com/noop/ble/WhoopBleClient.kt) has a 60-second backfill idle timer. EPOCH's approved trial was 15 seconds including notification setup. These budgets serve different purposes. The export cannot establish how long the device had after accepting the command. The prior trial cannot be repeated or extended under the original approval.

### Layout 18 motion candidate (#43)

[OpenStrap protocol](https://github.com/OpenStrap/protocol/blob/0a7160d4a6101ea5adb34a0fd3529f61a8039d7f/lib/src/gen5_records.dart#L266-L276) reports a cumulative field at inner offset 49. [Edge](https://github.com/OpenStrap/edge/blob/415e32bfb8882e88c822c9e6b8d5caa2d9c87472/test/band_step_counter_test.dart) interprets it as steps. The protocol authors caution that the semantics remain uncertain. EPOCH reads LE16 at frame offset 57 after existing layout and CRC checks. Use only consecutive seconds within one local day in the bounded deduplicated archive. Skip negative differences including wraps and changes above eight per second as a conservative experimental filter. Partial observed increments have no conversion to validated steps. No use for scoring. No new acquisition path.

## Metric mapping

See [WHOOP 5 metric evidence](WHOOP5_METRICS.md) for field offsets, confidence, calculations and validation priorities after 8.0.6.

## 0.9.0 SYNC-09: newly authorized, bounded experiment

The owner authorized one separate device attempt using 96 then 22, with no historical result ACK, trim, clock, mode-exit, reset or retry. Community implementations disagree on whether 96 is needed for WHOOP 5.0 history; it is **not verified on firmware 50.44.1.0**. The command 96 payload is one zero byte, using the same format-1 framed envelope as 22, and the app queues 22 no earlier than 500 ms after successful GATT write callback for 96. A confirmed GATT write is **not** proof of firmware acceptance; log distinct WHOOP command-response outcomes. The 30-second cap includes CCCD configuration and can be reached before transfer. A successful history START / type-47 frame is the milestone, not a full drain. At first END stop and disconnect without ACK. A remote firmware may retain sync mode despite GATT disconnect; no 97 is sent under this permission. Preserve private source frames in a new bounded, no-backup archive; original 0.8 trial archive and flags are untouched. Record failures and unknown layout without repeating.

Supporting evidence: https://github.com/Sophonbot0/whoop-vault (author reports 96 then 22) and https://github.com/wwsqhf/Whoop/blob/main/docs/PROTOCOL.md (independent implementation reports 22 alone). Hardware results are not transferable between firmware versions.

## 0.9.1 post-trial outcome and response state machine

Owner redacted export reports 0003/4/5/7 CCCD OK, one 20-byte other reply, previous 0.8 trial consumed and SYNC-09 stopped after interpreting WHOOP 96 as refused. No Android 96 GATT write callback was recorded before close, but a response can precede the write callback. The original report lacks the numeric result byte and cannot establish whether 96 returned failure (0), unsupported (3), or another code. There is no type-47 data; command 22 wasn't sent.

0.9.1 logs numeric result code, explicit pending/success/failure, and GATT write callback status independently. The 22 gate now demands both GATT-success and WHOOP-96-success (and 500ms after callback). It does not send any new command type, reset trials, change data retention or claim firmware compatibility. A future physical test requires fresh owner approval; merely building/installing this version cannot create another right to test.

## 0.9.2 passive receive-only diagnostic trace

The owner supplied a checksum-valid 20-byte notify screenshot on channel 0003: `AA010C0001002711242416C4010B000053891F5E`. Its type=36, offset9=0x24, offset10=0x16 (opcode22), offset11=0xC4, offset12=0x01. Offset9 plausibly holds sequence but offset11 has not been verified as a sequence on this firmware; no status meaning may be inferred without ground truth. The image may be nRF Connect's last-value view, not a fresh response to current command. Event channel 0004 has a type48 record, but no type47 archive observed. This justifies detailed passive reassembly/CRC and raw byte-position metadata logging rather than guessing undocumented opcode semantics.

EPOCH 0.9.2 passive mode subscribes to notifications 0003/4/5/7, records CRC validity and typed metadata, redacts payloads and exports via MediaStore Downloads. **It does not transmit any WHOOP proprietary command.** Synthetic offline matrix generates candidate frames for two previously approved command identifiers without sending any of them. Hardware brute forcing is not approved because candidate codes/payloads may have unpredictable storage or session effects.
