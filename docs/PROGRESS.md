# Progress
Last session: 2026-12-26: phase KB done (tags step-KB1 .. step-KB4) and AC1 done (tag step-AC1, documents only).
AC1: docs/analysis/16-accessibility.md: WCAG 2.2 AA as the checklist (Q347-Q352 all a), the requirements per
criterion, the limits (no JavaFX screen reader bridge on Linux; the main window's JFXPanel still to check in AC2),
and the steps AC2-AC6 in PLAN; YT1 now waits for AC6.
KB4: maximized windows, centered queue entry, one tray icon (MainShell, shared stfu-desktop-tray), closing asks without
a visible tray, setting "Kein Tray-Symbol sichtbar". Merged without a green macOS job (no runner twice, owner's word).
Checked by hand only, not yet done: the AWT tray icon, its menu and the notifications on it (needs a real desktop).
Full build at KB4: 2579 tests green after one fix. Not changed: watch() still lists the tree before registering.
Next: AC2 (accessibility facts), Gate: stop.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
