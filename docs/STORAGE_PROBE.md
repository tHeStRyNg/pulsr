# EPOCH Health 0.5 · experimental storage metadata

[TechInsights teardown](https://electronics360.globalspec.com/article/23159/techinsights-teardown-whoop-5-0) reports an Ambiq MCU, 512 MB Micron SLC NAND and Winbond serial flash. History placement and physical addresses remain unknown. [Community transport observations](https://github.com/ryanbr/noop/blob/2a1de7609843b095505274ad6fc811757210be80/docs/PROTOCOL_TRANSPORT.md) describe logical page cursors and a record estimate. Acknowledging history may advance the trim boundary. No acknowledgements, transfer requests or firmware operations are implemented.

Disconnect 0.4 first. In Device · 0.5 select only your own strap, wait for discovery, then explicitly confirm Check strap storage → Query range. Cancel unexpected pairing prompts. One check per connection. This temporarily enables command responses on fd4b0003 and sends only HELLO and GET_DATA_RANGE via fd4b0002. Reports are experimental. If cleanup is unconfirmed, disconnect.

After a successful check, stop recording, wear the strap disconnected for 15 minutes, then reconnect and repeat in the same app process. Compare write position, wrap field and record estimate. The baseline stays in memory only for the matching Bluetooth identity. Movement cannot prove which measurements were stored. Timeouts and zero estimates cannot prove empty storage. Do not share identifiers, raw frames or personal readings.

Health shows phone-side reception gaps of at least 60 missing seconds between observations. Offline replay tests flag conflicts, duplicates and timestamps outside the expected window. Future batch sync requires separate authorization, verified clocks, durable staging, deduplication and recovery testing. No strap measurements imported yet.
