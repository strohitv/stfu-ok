# Progress
Last session: 2026-12-28: AC5 first run by the owner (Windows 11): YouTube sign-in not possible, so most of the list
is unchecked; the owner runs it again after phase YT. Finding K2 (F10 read the bar's menus only as "Menu item"):
JavaFX's MenuBarButton gives no text to the reader; fixed in AccessibleViews (both programs), test in
AccessibleViewsTest. Recorded in docs/test-lists/AC5.md section 1b.
AC5 is [!]: Q370 asks how AC5 ends (recommended: done now, plus a step AC5b after phase YT). Branch
step/AC5-screen-reader-check, no tag. README gets its AC5 note once Q370 is answered.
Order (owner 2026-12-28): AC (AC5), BUG1 right after AC5, CS (CS3 next, Gate: test list), TI, MG, YT without YT4,
G, YT4, LR, H.
Test JARs (stfu-app/target/stfu-ok-windows-test.jar, stfu-ok-playlistservice-control/target/
stfu-ok-playlistservice-control-windows-test.jar) are from before K2; rebuild them for the next run (a clean build
deletes them; swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264, Q370. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
