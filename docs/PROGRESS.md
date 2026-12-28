# Progress
Last session: 2026-12-28: AC5 done (tag step-AC5, DEC Q370 a). The owner's first run (Windows 11) had no YouTube
sign-in; finding K2 (F10 read the bar's menus only as "Menu item") fixed in AccessibleViews (both programs), test in
AccessibleViewsTest; recorded in docs/test-lists/AC5.md section 1b, README section "Accessibility (phase AC)".
New step AC5b at the end of phase YT: the owner runs the AC5 list again with a signed-in channel.
Next: BUG1 (the tray icon does nothing on KDE Plasma, Gate: test list), then CS3 (Gate: test list).
Order (owner 2026-12-28): BUG1, CS, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs (stfu-app/target/stfu-ok-windows-test.jar, stfu-ok-playlistservice-control/target/
stfu-ok-playlistservice-control-windows-test.jar) are from before K2; rebuild them for AC5b (a clean build deletes
them; swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
