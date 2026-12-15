# EPOCH HEALTH 0.8.9 · CCCD visibility

EPOCH 0.8.9 records its own requested CCCD operations and Android GATT write callbacks. A characteristic discovered with a 2902 descriptor does **not** mean notifications have been subscribed. The report separates *not requested by EPOCH*, *enable/disable queued*, *enabled/disabled confirmed*, and failed or untracked callbacks. Successful Android GATT callbacks confirm the operation, not that the wearable will actually transmit sensor records.

- Standard HR `2A37` is subscribed during normal recording.
- Proprietary response `0003` is subscribed and unsubscribed during a manually approved range check.
- Proprietary `0004`, `0005`, and `0007` are not automatically subscribed during ordinary recording.
- The previous one-shot history trial remains spent; no repeat, ACK, trim, additional history request, device reset, bond change or firmware operation is permitted or added.

## Reading the 0.8.8 baseline

Three owner-supplied redacted reports on WHOOP firmware 50.44.1.0 showed 0003 returning checksum-valid HELLO and range replies, while 0004, 0005 and 0007 received no notifications. These channels were **not** subscribed during ordinary range checks. Therefore, zero notification counts cannot establish missing capabilities, sensor availability, account entitlement or protocol authentication. History START and records were absent from a *single persisted earlier trial*, not three new attempts. Android LE encryption status was reported as unknown; do not infer it from the bond state.

## 0.8.9 phone acceptance

1. Install only if it updates in place; GitHub Actions debug signatures may differ from locally signed APKs. Never uninstall to fix a mismatch because private records may be lost.
2. Connect WHOOP normally for two minutes, open Device → BLE channel monitor and save a redacted diagnostic report.
3. Expect `2A37 · enabled confirmed` after successful subscription, `0003/0004/0005/0007 · not requested by EPOCH` before any optional range check, and actual HR notifications on 2A37. Monitoring alone should transmit no WHOOP proprietary command.
4. Only if independently authorized to run the existing manual storage-range check, observe `0003 · enabled confirmed` during the check and `0003 · disabled confirmed` after successful cleanup. A saved report after cleanup may show only the latter. Do not rerun the history trial.
5. Share only redacted transition labels, counters and relative timings; keep private records, addresses and raw packets out of GitHub.

The monitor observes only EPOCH callbacks. Physical sensor operation, background recording and history extraction remain separate acceptance gates.

---

## Previous 0.8.8 monitor reference

# EPOCH HEALTH 0.8.8 · Passive BLE channel monitor

Device shows what the current Android GATT client received on the selected wearable. A BLE service groups characteristics. Each characteristic can support reads, writes, notifications or indications. A characteristic can multiplex multiple message types. A scanned advertisement, a discovered capability, a subscription and a delivered measurement are separate observations.

| UUID or prefix | Expected role | Evidence available |
|---|---|---|
| 180D / 2A37 | Standard Heart Rate Measurement | Accepted HR packets with or without RR and rejected packets. Count is per notification, not per beat. |
| fd4b0002 | Phone to strap command path | Write completion callbacks. GATT success alone cannot confirm command acceptance. |
| fd4b0003 | Strap replies | Checksum-valid response types, including hello, range and history replies. |
| fd4b0004 | Events | Expected event channel. Actual frame types counted independently of channel name. |
| fd4b0005 | Data | May carry several record layouts. A reply, metadata or event alone is not a historical record. |
| fd4b0007 | Diagnostics / Memfault | Community label only. Unknown content is never exported. |

Gen5 service prefix fd4b0001. Mapping references [OpenStrap](https://github.com/OpenStrap/protocol/blob/0a7160d4a6101ea5adb34a0fd3529f61a8039d7f/lib/src/band.dart#L60-L66) and [wearable5.0](https://github.com/LeonardSEO/wearable5.0/blob/a43505fa7357675ae4e48250188ce875cccf38b6/python/whoop5/whoop5_protocol.json#L14-L56). Expected roles do not establish availability on every firmware.

## Reading a report

- A CCCD is the descriptor controlling notifications or indications. CCCD callbacks include setup and cleanup. The monitor adds no subscriptions. A silent channel may simply have no subscription. Normal recording may show only 2A37.
- A notification may carry a fragment or several messages. Reassembly is isolated by connection and allowlisted characteristic. Only complete format-1 frames passing header and payload checks receive a classification. The parser supports frames up to 4096 bytes. Unrecognized or incomplete traffic contributes to notification counts without necessarily producing a frame.
- The last 24 milestones include descriptor and write callbacks, first HR delivery, first recognized frame of each category and replies. Times are relative to connection. Android scheduling affects timing. The longest HR gap compares successive notification arrivals. Silence after the final packet has no measured endpoint.
- [Android GATT](https://developer.android.com/develop/connectivity/bluetooth/ble/transfer-ble-data) exposes the app's own callbacks. A bond describes saved pairing state. Refresh Android link status samples the public [LE encryption status](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#getEncryptionStatus(int)) where available from API 36.1. Missing support, a null response or an error means unknown. Neither this nor a checksum proves application-level authorization. A [50.43.1.0 report](https://github.com/OpenStrap/edge/issues/673) describes a signed token on another band. No conclusion about this unit follows.
- The monitor holds one previous summary in process memory across automatic reconnection. A new manual selection or Clear previous summary removes it. Save before changing devices. Only a user-reviewed export writes the report. No raw packet dump, keys, device addresses or individual biometric values are included. Firmware, relative timing and coverage still deserve private handling. Existing recording and private archive policies are unchanged.

## Optional nRF Connect comparison

1. Keep the official app disabled. Connect EPOCH to your own band. Wait two minutes with the phone nearby. Check Device → BLE channel monitor. Tap Refresh Android link status. Preview and save the report. Do not run storage analysis or history trials for this check.
2. Stop EPOCH recording before starting another client. This creates a deliberate recording gap. In [nRF Connect for Mobile](https://www.nordicsemi.com/Products/Development-tools/nRF-Connect-for-mobile) select only your own wearable. If connection would require changing bonds, skip this step.
3. Inspect discovered 180D and fd4b0001 service trees. Record characteristic UUIDs, access properties and presence of descriptor 2902. Leave all controls untouched. No writes, notification toggles, pairing changes, firmware tools or raw logs are needed.
4. Disconnect nRF Connect and reconnect EPOCH. Check live HR resumes. Share only a reviewed report and cropped service rows if desired. Exclude personal values, other devices, device names, serial numbers and addresses. A difference in service discovery alone cannot explain subscription state or prove a firmware restriction.
