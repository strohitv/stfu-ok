# Progress
Last session: 2026-12-29: CS7 first Windows run ([!]), BUG3 (tag step-BUG3), BUG3a version 2 in work ([!]).
Order (owner 2026-12-29): bug fixes first: BUG3a, BUG4, BUG5, then CS7a (mock JAR), CS7b, CS7; then RN, TI, MG, YT
without YT4, G, YT4, LR, H. AC5b is part of the big Windows check CS7 (DEC Q378).
BUG3a [!], branch step/BUG3a-name-menu-popups (pushed, NOT merged: its CI is red on tests 10 and 12 by design):
popups named (AccessibleViews), F10 focuses the first entry one pulse later (FirstMenu); Windows CI (event recorder,
MenuNamesWindowsIT) green for F10. Open: Q383 (arrow keys into the next menu / a sub menu), Q384 (test 7).
Findings: docs/test-lists/BUG3a.md. Throw-away tests: spike/BUG3a-red-on-windows (never merged).
CS7 results: docs/test-lists/CS7.md. Never again a check by hand that is not ensured to work from start to finish.
Next: Q383, Q384, then finish BUG3a; BUG4, BUG5 do not wait for it (settings list layout in both programs, Q377).
Test JARs for Windows: rebuild for the next Windows check (swap the Windows JavaFX JARs into the boot JARs).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245).
Main and tags not pushed.
