# Progress
Last session: 2026-12-28: CS1 and CS2 done (tags step-CS1, step-CS2). Order (owner 2026-12-28): AC (AC5 open), CS,
TI (template import), YT without YT4, G, YT4, LR, H. CS1 and CS2 ran before AC5 at the owner's request.
AC5 open (branch step/AC5-screen-reader-check, merged so far, no tag): the owner runs docs/test-lists/AC5.md on
Windows 11; each finding gets a failing test and a fix, then the accessibility guide and README; K1 already fixed.
CS2: the spike (branch spike/CS2-roslyn, pushed, never merged; DEC Q368) loaded Roslyn 1.3.2 from an old-style lib
folder with an AssemblyResolve handler, no App.config; all checks green (analysis/17 section 6). The owner decides
whether the spike branch is deleted on GitHub.
Next: CS3 (core and settings, Gate: test list). CS4 waits for Q369 (build the host with the Framework's csc.exe).
Test JARs (rebuilt after K1): stfu-app/target/stfu-ok-windows-test.jar and
stfu-ok-playlistservice-control/target/stfu-ok-playlistservice-control-windows-test.jar (a clean build deletes them;
swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264, Q369. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
