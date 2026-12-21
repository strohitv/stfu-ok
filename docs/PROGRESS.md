# Progress
Last session: 2026-12-21: PS1 done (analysis and questions; tag step-PS1 after green CI).
Owner answers: DEC "Answers in PS1" and X9 (the service runs on ANY machine, a Pi was only
one example). Three parts (Q302): headless service stfu-ok-playlistservice, window in stfu-ok,
control program "STFU-OK Playlistservice"; HTTP with JSON, HTTPS, access key; user or system
service with an admin prompt (Q304, Q310), run as the user who set it up (Q311).
Analysis: docs/analysis/15-playlistservice-old.md. CLAUDE.md covers legacy-playlistservice/.
PLAN.md: PS2-PS10 planned (core, persistence, YouTube, service app, client, window, stfu-ok
integration, control program, upload step, service setup, delivery and server guide).
Next step: PS2 Service core (Gate: test list, docs/test-lists/PS2.md). KB1 now depends on PS10.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Schema version 12. Main and tags step-F6..F18 not pushed.
