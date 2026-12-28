# Progress
Last session: 2026-12-28: AC5 (tag step-AC5), BUG1 analysis (tag step-BUG1), BUG1a done (tag step-BUG1a).
BUG1a: on Linux the tray is a StatusNotifierItem (SniAppTray, stfu-desktop-tray, dbus-java 5.2.2) where the watcher
has a host, else AWT (SystemAppTray); one left click opens the window; it registers again at a new watcher. Both
programs wired; the control program asks on closing when no icon shows. SniAppTrayIT runs on Linux only (the Windows
runner's embedded daemon dropped connections). Checked on real Plasma 6.8.3 Wayland via D-Bus calls only.
OWNER: BUG1a item 9 by hand (Plasma: both icons, one left click opens, plasmashell --replace brings it back).
Next: BUG1b (the tray menu over com.canonical.dbusmenu, Gate: test list), then CS3 (Gate: test list).
Order (owner 2026-12-28): BUG1b, CS, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs for Windows are from before K2; rebuild them for AC5b (a clean build deletes them; swap the Windows JavaFX
JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
