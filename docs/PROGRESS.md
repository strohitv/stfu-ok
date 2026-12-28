# Progress
Last session: 2026-12-27/28: AC2b, AC2c, AC3, AC4, AC4b, AC6 done (tags step-AC2b .. step-AC6). AC6 came before AC5
(owner 2026-12-28): AC5's findings are added to AC6's texts later.
AC5 in progress (branch step/AC5-screen-reader-check, merged so far, no tag): the owner's checklist is
docs/test-lists/AC5.md (preparation, 9 points per window, W1-W15 and C1-C3, the open Windows checks). K1 fixed: the
audit counts a single letter ("x", "T") as no name; the seven such buttons are named (a11y.clearQueue etc.).
Next in AC5: the owner runs the checklist on Windows 11; each finding gets a failing test and a fix, then
docs/accessibility-guide.md and README get what was found; then tick AC5, tag step-AC5, then CS1 (owner 2026-12-28: AC, CS, YT without YT4, G, YT4).
Test JARs (rebuilt after K1): stfu-app/target/stfu-ok-windows-test.jar and
stfu-ok-playlistservice-control/target/stfu-ok-playlistservice-control-windows-test.jar (a clean build deletes them;
swap the Windows JavaFX JARs into the boot JARs).
X12: C# script compatibility on Windows, only a placeholder phase CS in PLAN.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
