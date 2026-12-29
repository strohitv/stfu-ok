# Progress
Last session: 2026-12-29: CS7 first Windows run ([!]), answers Q264/Q376-Q378, BUG3 analysed ([!]); tags to step-PS11.
Order (owner 2026-12-29): bug fixes first: BUG3, BUG4, BUG5, then CS7a (mock JAR), CS7b, CS7; then RN, TI, MG, YT
without YT4, G, YT4, LR, H. AC5b is part of the big Windows check CS7 (DEC Q378).
BUG3: docs/test-lists/BUG3.md. Likely cause (JavaFX 27.0.1.1 sources, not seen on Windows): our F10 (DEC Q262 a)
opens the first menu's popup, whose item list is a UIA "Menu" without a name; the K2-named bar buttons never get
the reader's focus. Open: Q379 (the fix), Q380 (a Windows CI check over UI Automation before the owner checks).
CS7 results: docs/test-lists/CS7.md. Items that need a sign-in run with the mock JAR of CS7a; never again a check
by hand that is not ensured to work from start to finish.
Next: wait for Q379/Q380; BUG4 and BUG5 (both programs' settings get the list layout, DEC Q377) do not depend on it.
Test JARs for Windows: rebuild for the next Windows check (swap the Windows JavaFX JARs into the boot JARs).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
