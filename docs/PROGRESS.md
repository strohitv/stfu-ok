# Progress
Last session: 2026-12-26: phase KB done (tags step-KB1 .. step-KB4). KB4: main window and templates window maximized,
queue entry centered, one tray icon for stfu-ok (menu Q345 a, MainShell on the shared module stfu-desktop-tray that
the control program uses too), closing asks without a visible tray, setting "Kein Tray-Symbol sichtbar" (key
ui.noVisibleTray, no migration). Full build: 2579 tests, one bug found and fixed (tray shell only for the desktop UI).
KB4 CI: Windows and both Ubuntu jobs green; macOS got no runner twice, merged without it on the owner's word.
Checked by hand only, not yet done: the AWT tray icon, its menu and the notifications on it (needs a real desktop).
KB3: stfu-ui-keys (window keys, tooltips, menu bars, overview F1, Q341-Q344).
Not changed: watch() still lists the tree before registering (owner to decide whether that is worth a fix).
Next: AC1 (accessibility requirements, Gate: stop), prepared with questions.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
