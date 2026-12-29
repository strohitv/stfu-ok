# Progress
Last session: 2026-12-29: CS7 first Windows run ([!]), BUG3 (tag step-BUG3), BUG3a stopped ([!]).
Order (owner 2026-12-29): bug fixes first: BUG3a, BUG4, BUG5, then CS7a (mock JAR), CS7b, CS7; then RN, TI, MG, YT
without YT4, G, YT4, LR, H. AC5b is part of the big Windows check CS7 (DEC Q378).
BUG3a [!], docs/test-lists/BUG3a.md: Windows CI (UI Automation) shows the bar buttons named (K2 works, German and
English); event recording (Q381 a) shows the popup's Menu element has no name and our F10 sends no focus event.
Open: Q382 (how our F10 leads into the menu; recommended b). Throw-away tests: spike/BUG3a-red-on-windows (never
merged; holds the Windows UI Automation test, the event recorder and unit test 1).
CS7 results: docs/test-lists/CS7.md. Never again a check by hand that is not ensured to work from start to finish.
Next: Q382, then BUG3a; BUG4, BUG5 do not wait for it (both programs' settings get the list layout, DEC Q377).
Test JARs for Windows: rebuild for the next Windows check (swap the Windows JavaFX JARs into the boot JARs).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
