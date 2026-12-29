# Progress
Last session: 2026-12-29/30: CS7 first Windows run ([!]), BUG3, BUG3a, BUG4 done (tags up to step-BUG4).
Order (owner 2026-12-29): bug fixes first: BUG5, then CS7a (mock JAR), CS7b, CS7; then RN, TI, MG, YT without
YT4, G, YT4, LR, H. AC5b is part of the big Windows check CS7 (DEC Q378).
BUG3a (docs/test-lists/BUG3a.md): AccessibleViews names every opened menu popup; a popup of a menu bar opened with the
keyboard (F10 via FirstMenu, arrow keys, sub menus) gets its focus one pulse later (same-pulse focus never reached
Windows). MenuNamesWindowsIT records Windows' UI Automation events on CI (uia/record.ps1). Narrator itself not heard
yet: part of the big Windows check. Throw-away branch spike/BUG3a-red-on-windows (pushed, never merged).
CS7 results: docs/test-lists/CS7.md. Never again a check by hand that is not ensured to work from start to finish.
BUG4 (docs/test-lists/BUG4.md): the Legacy C# folder is checked when chosen or the field is left (port
check(caller, folder), EDIT_SCRIPTS); Enter still saves (DEC Q385 a).
Next: BUG5 (windows taller than the screen; settings list layout in both programs, Q377; Gate: test list).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245).
Main and tags not pushed. Windows test JARs: rebuild for the next Windows check.
