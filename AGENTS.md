# Pulsr engineering rules

Develop Android on a dedicated branch of tHeStRyNg/pulsr. Preserve main, Git history, upstream MIT attribution, Shared, iOS and Watch. Use issue-linked commits and PR review. Require explicit approval for merging main, releases, costs, hardware modifications or disclosure of private data.

Read PROJECT_MEMORY.md, SESSION_HANDOVER.md and ROADMAP.md. Keep implementation and verification separate. Update these documents and CHANGELOG.md at significant handovers. Run docs/TESTING.md checks before pushing. Record failing tests honestly. No stable claim without physical acceptance.

Keep BLE and UI outside scoring. Follow Shared/ScoreEngine.swift and docs/ALGORITHMS.md. Use nullable measurements, source metadata, method-specific HRV and minute averages. Never mix demo with physical data. No account, telemetry or network by default. No captures, identifiers, signing keys, databases or credentials in Git.

Only standard HR CCCD configuration is in scope for this diagnostic. No firmware, reset, vendor commands, cryptographic bypass, cloud access or unapproved writes. Review third-party rights before importing anything. Community hardware claims are leads only.
