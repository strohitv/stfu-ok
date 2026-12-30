# Progress
Last session: 2026-12-29/30: CS7 first Windows run ([!]), BUG3, BUG3a-BUG5b, CS7a1-CS7a3 done (tags up to step-CS7a3).
Order (owner 2026-12-29): CS7b, CS7; then RN, TI, MG, YT without YT4, G, YT4, LR, H. AC5b is part of CS7 (DEC Q378).
CS7b [!] on branch step/CS7b-ensure-the-windows-check (pushed, not merged): test list accepted; MockWindowsIT,
MockUploadIT, ControlWithServiceMockIT (headless), ControlWindowsSmokeIT and MockLegacyCSharpIT (Windows CI step
"windows smoke", failsafe execution windows-smoke) green; the checklist is in docs/test-lists/CS7b.md.
Waits for Q396: MockWindowsSmokeIT found five windows whose focused control has no name (no ListView or TableView is
named; table rows and the "Neue Funktionen" pane neither). CI stays red on Windows until that is fixed.
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
HostFixture (stfu-adapter-legacy-csharp) is shared as a test JAR; its stand-in source is in its test resources.
CS7 results: docs/test-lists/CS7.md. Never again a check by hand that is not ensured to work from start to finish.
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245).
Main and tags not pushed.
