# Progress
Last session: 2026-12-28: AC5, BUG1, BUG1a and BUG1b done (tags step-AC5, step-BUG1, step-BUG1a, step-BUG1b).
BUG1a/b: on Linux the tray is a StatusNotifierItem (SniAppTray, stfu-desktop-tray, dbus-java 5.2.2) where the
watcher has a host, else AWT (SystemAppTray); left click opens the window; the right-click menu is served over
com.canonical.dbusmenu (/MenuBar) with the entries both programs already had; refreshMenu sends LayoutUpdated.
SniAppTrayIT runs on Linux only. Checked on real Plasma 6.8.3 Wayland via D-Bus calls (busctl), not real clicks.
OWNER: BUG1b item 7 by hand (right-click menu in both programs, entries follow the run state and work); BUG1a item 9
(control program's icon, plasmashell --replace).
Next: CS3 (core and settings, Gate: test list).
Order (owner 2026-12-28): CS, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs for Windows are from before K2; rebuild them for AC5b (a clean build deletes them; swap the Windows JavaFX
JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
