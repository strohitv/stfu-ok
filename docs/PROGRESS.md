# Progress
Last session: 2026-12-26: phase KB done (tags step-KB1 .. step-KB4), AC1 and AC2 done (tags step-AC1, step-AC2).
AC2: facts with sources in docs/analysis/16-accessibility.md section 2a: no JavaFX screen reader bridge on Linux;
the main window's (and the control program's) JFXPanel most likely hides its content from screen readers (JavaFX 27
classes checked, a forum report; not run with a screen reader). Audit (test tool AccessibilityAudit +
AccessibilityReportTest): 124 findings in 21 views, docs/analysis/16b-accessibility-audit.md.
Q353 answered (b) 2026-12-27 after the owner's Narrator check: the main window and the control program become JavaFX
Stages, the Windows taskbar progress moves with them (new steps AC2b, AC2c; CLAUDE.md UI rule changed).
KB4: tray icon (MainShell, shared stfu-desktop-tray), closing asks without a visible tray, maximized windows, setting
"Kein Tray-Symbol sichtbar"; merged without a green macOS job (no runner twice, owner's word).
Checked by hand only, not yet done: the AWT tray icon, its menu and the notifications on it.
Next: AC2b (taskbar progress on a Stage), then AC2c; AC4 does not depend on them.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
