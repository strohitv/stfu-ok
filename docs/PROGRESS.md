# Progress
Last session: 2027-01-02: BUG8 ([!] Q407) on branch step/BUG8-menu-right-key (pushed, not merged).
Order (owner 2026-12-31): AC7 before CS7; then CS7 (the owner's Windows check), RN, TI, MG, YT without YT4, G, YT4, LR, H.
BUG7 done (tag step-BUG7): tests use target/test-data-home as data folder.
BUG8: MenuNamesWindowsIT test 10 is flaky because the robot's first key goes to the runner's terminal (Windows'
foreground window), not the app (docs/test-lists/BUG8.md). Test list accepted (P1-P3). The own-step P2 (commit
"run the desktop ui tests twice") did not lose the key (run 53317205897): Q407. P1 (retry a lost key) is written,
not committed: patch in the side-session notes folder (BUG8-P1-retry-lost-key.patch); apply after the answer.
Throw-away branch spike/BUG8-lead-in-timing (pushed, never merge; one commit held the untracked snapshot spike,
removed in the next); delete it after BUG8 if the owner wants.
Untracked spike stfu-ok-adapter-ui/src/test/kotlin/spike/ (2026-12-18): never commit it.
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
Next: answer Q407, finish BUG8; then CS7 (Gate: stop, the owner).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245). Main and tags
not pushed.
