# Progress
Last session: 2026-12-29/30: CS7 first Windows run ([!]), BUG3, BUG3a, BUG4, BUG5a done (tags up to step-BUG5a).
Order (owner 2026-12-29): bug fixes first: BUG5b, then CS7a (mock JAR), CS7b, CS7; then RN, TI, MG, YT without
YT4, G, YT4, LR, H. AC5b is part of the big Windows check CS7 (DEC Q378).
BUG3a: menu popups named, keyboard-opened menus focus an entry one pulse later; MenuNamesWindowsIT checks it on
Windows CI; Narrator not heard yet (big Windows check). Throw-away: spike/BUG3a-red-on-windows (never merged).
CS7 results: docs/test-lists/CS7.md. Never again a check by hand that is not ensured to work from start to finish.
BUG4 (docs/test-lists/BUG4.md): the Legacy C# folder is checked when chosen or the field is left (port
check(caller, folder), EDIT_SCRIPTS); Enter still saves (DEC Q385 a).
BUG5a: FitToScreen (stfu-ui-keys) keeps every window inside its screen; main lists shrink to 2 entries (DEC Q388 a).
Next: BUG5b (settings pages in both programs, test list accepted: docs/test-lists/BUG5.md tests 9-19).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245).
Main and tags not pushed. Windows test JARs: rebuild for the next Windows check.
