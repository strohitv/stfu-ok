# Progress
Last session: 2026-12-27/28: AC2b-AC4b, AC6 and CS1 done (tags step-AC2b .. step-AC6, step-CS1). Order (owner
2026-12-28): AC (AC5 open), CS, YT without YT4, G, YT4, LR, H. CS1 ran before AC5 at the owner's request.
AC5 open (branch step/AC5-screen-reader-check, merged so far, no tag): the owner runs docs/test-lists/AC5.md on
Windows 11; each finding gets a failing test and a fix, then the accessibility guide and README; K1 already fixed.
CS1: docs/analysis/17-csharp-compatibility.md (the old evaluator read in legacy-csharp/, a .NET host process with the
Roslyn DLLs of the user's old installation behind a second ScriptPort, requirements, risks); Q356-Q364 open in
QUESTIONS.md, reworked after the owner's plan (DEC "The legacy C# mode"; Q359 answered, Q365-Q367 new); CS2-CS7
proposed in PLAN. Next: the owner answers Q356-Q367 (Q363 changes CLAUDE.md), then CS2 (spike).
Test JARs (rebuilt after K1): stfu-app/target/stfu-ok-windows-test.jar and
stfu-ok-playlistservice-control/target/stfu-ok-playlistservice-control-windows-test.jar (a clean build deletes them;
swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
