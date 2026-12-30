# Progress
Last session: 2026-12-29/30: CS7 first Windows run ([!]), BUG3, BUG3a-BUG5b, CS7a1-CS7a3, CS7b done (tag step-CS7b).
Order (owner 2026-12-29): CS7 (the owner's Windows check), then RN, TI, MG, YT without YT4, G, YT4, LR, H.
CS7b: the checklist for CS7 is docs/test-lists/CS7b.md ("The checklist"), every item with its test or "by hand".
Windows CI step "windows smoke" (failsafe execution windows-smoke): MockWindowsSmokeIT, ControlWindowsSmokeIT,
MockLegacyCSharpIT; headless: MockWindowsIT, MockUploadIT, ControlWithServiceMockIT.
Q396 a: every list and table is named (label via AccessibleViews or a11y text, audit rule), rows by their cells
(CellsNamedRow), ticks by their row (RowNamedCheckBoxCell), release notes open on "Schließen"; KeyProbe sends
press and release. Open: Q397 (the notes' WebView cannot be read by a screen reader on Windows).
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
Next: CS7 (Gate: stop, the owner): JARs from scripts/windows-test-jars.sh and mvn package of one commit.
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245), Q397.
Main and tags not pushed.
