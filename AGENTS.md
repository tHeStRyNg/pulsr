# Pulsr engineering rules

Develop Android on a dedicated branch of tHeStRyNg/pulsr. Preserve main, Git history, upstream MIT attribution, Shared, iOS and Watch. Use issue-linked commits and PR review. Require explicit approval for merging main, releases, costs, hardware modifications or disclosure of private data.

Read PROJECT_MEMORY.md, SESSION_HANDOVER.md and ROADMAP.md. Keep implementation and verification separate. Update these documents and CHANGELOG.md at significant handovers. Run docs/TESTING.md checks before pushing. Record failing tests honestly. No stable claim without physical acceptance.

Keep BLE and UI outside scoring. Follow Shared/ScoreEngine.swift and docs/ALGORITHMS.md. Use nullable measurements, source metadata, method-specific HRV and minute averages. Never mix demo with physical data. No account, telemetry or network by default. No captures, identifiers, signing keys, databases or credentials in Git.

The owner explicitly approved one opt-in WHOOP 5 storage-range probe in addition to standard HR CCCD configuration. Allow only the command-response notification subscription and cleanup, GET_HELLO (145) and GET_DATA_RANGE (34) after an explicit in-app confirmation on the selected strap. Never repeat on reconnect. Except for the one-time trial below, no record transfer. No acknowledgements, trim, time or configuration commands, firmware, reset, bond management, cryptographic bypass, cloud access or other unapproved writes. Review third-party rights before importing anything. Community hardware claims are leads only.

For 0.8 the owner explicitly approved one manually confirmed WHOOP 5 history trial on the selected device after successful range and cleanup. Subscribe to the command and data notifications and send command 22 once. Disconnect at first end marker, 64 KiB, 15 seconds or error, whichever comes first. No automatic repeats, acknowledgements, trim, clock, reset or firmware changes. Quarantine records locally, exclude from scoring and Git. The approval does not extend to further trials or automatic sync.
