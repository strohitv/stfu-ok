# Progress
Last session: 2026-12-28: CS1 and CS2 done (tags step-CS1, step-CS2). Order (owner 2026-12-28): AC (AC5 open), CS,
TI (template import), MG (migration assistant), YT without YT4, G, YT4, LR, H.
AC5 open (branch step/AC5-screen-reader-check, merged so far, no tag): the owner runs docs/test-lists/AC5.md on
Windows 11; each finding gets a failing test and a fix, then the accessibility guide and README; K1 already fixed.
CS2: the spike (branch spike/CS2-roslyn, never merged, deleted with the owner's OK; DEC Q368) loaded Roslyn 1.3.2 from an old-style lib
folder with an AssemblyResolve handler, no App.config; all checks green (analysis/17 section 6).
Next: CS3 (core and settings, Gate: test list). Q369 answered (a): the host is built with the Framework's csc.exe.
BUG1 in PLAN ("Open bugs"): the tray icon does nothing on KDE Plasma 6.8.3 (Wayland); fixed right after AC5.
Test JARs (rebuilt after K1): stfu-app/target/stfu-ok-windows-test.jar and
stfu-ok-playlistservice-control/target/stfu-ok-playlistservice-control-windows-test.jar (a clean build deletes them;
swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
