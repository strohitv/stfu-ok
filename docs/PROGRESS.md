# Progress
Last session: 2026-12-28: CS1 done (tag step-CS1), all CS1 questions answered (DEC "The legacy C# mode", "Answers
to the CS1 questions", CLAUDE.md line "Legacy C# Support"). Order (owner 2026-12-28): AC (AC5 open), CS, TI
(template import), YT without YT4, G, YT4, LR, H.
AC5 open (branch step/AC5-screen-reader-check, merged so far, no tag): the owner runs docs/test-lists/AC5.md on
Windows 11; each finding gets a failing test and a fix, then the accessibility guide and README; K1 already fixed.
CS2 [!] (branch step/CS2-roslyn-spike, merged): Q368 asks how the spike may run; "never committed" and "on Windows
CI" conflict, and this machine has no .NET. Next: the owner answers Q368, then CS2.
Test JARs (rebuilt after K1): stfu-app/target/stfu-ok-windows-test.jar and
stfu-ok-playlistservice-control/target/stfu-ok-playlistservice-control-windows-test.jar (a clean build deletes them;
swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264, Q368. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
