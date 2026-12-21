# Progress
Last session: 2026-12-21: PS1 done (tag step-PS1), PS2 Service core done (tag step-PS2 after green CI).
PS2: modules stfu-ok-playlistservice-core and -testkit (no dependency on stfu-core, P1);
ChannelPort, TaskPort, ServiceStartPort; TaskEngine with one timer, publication rule (only
public, publishAt + 10 s, hourly, 30 days), retries (1/5/15/60 min, hourly, 7 days), quota
pause for all tasks (LA midnight + random), revoked channels wait, duplicate check, versions,
filters with changedAfter, SecretText redaction; contracts for channel/task repo and token
store; characterization tests; differences in docs/analysis/15 section 10.
Test list docs/test-lists/PS2.md (accepted, P1-P9). CLAUDE.md: Markdown-only branches skip CI.
Next step: PS3 Service persistence (Gate: test list). PS4 (YouTube adapter) also depends only on PS2.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Schema version 12. Main and tags step-F6..F18, step-PS1 not pushed.
