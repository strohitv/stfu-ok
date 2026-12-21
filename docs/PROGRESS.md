# Progress
Last session: 2026-12-21: PS1 (playlist service) analysed, blocked [!] on questions Q272-Q301.
Branch step/ps1-playlist-service (not pushed, not merged: the step is not done).
Owner frame: own program, one instance, background, may run 24/7 on another computer
(Raspberry Pi), stfu-ok menu entry opens its main window.
Analysis: docs/analysis/15-playlistservice-old.md (old REST API, task run, defects such as a
stuck task after a network error, private videos without schedule added at once).
Draft split PS2-PS9 in Q301; PLAN.md gets the real steps once the answers are in DECISIONS.md.
OWNER: answer Q272-Q301; revoke the Google API key in
legacy-playlistservice/service/.../utils/ServiceUpdater.java:28 (Q299); .gitignore now ignores legacy-*.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Next step after the answers: PS1 finishes with the PS2-PS9 plan, then PS2.
Schema version 12. Main and tags step-F6..F18 not pushed.
