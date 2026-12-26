# Progress
Last session: 2026-12-26: phase KB done (tags step-KB1 .. step-KB4), AC1 and AC2 done (tags step-AC1, step-AC2).
AC2: facts with sources in docs/analysis/16-accessibility.md section 2a: no JavaFX screen reader bridge on Linux;
the main window's (and the control program's) JFXPanel most likely hides its content from screen readers (JavaFX 27
classes checked, a forum report; not run with a screen reader). Audit (test tool AccessibilityAudit +
AccessibilityReportTest): 124 findings in 21 views, docs/analysis/16b-accessibility-audit.md.
Open: Q353 (JFXPanel: owner checks with Narrator, then Stage or known limit); AC3 waits for it.
KB4: tray icon (MainShell, shared stfu-desktop-tray), closing asks without a visible tray, maximized windows, setting
"Kein Tray-Symbol sichtbar"; merged without a green macOS job (no runner twice, owner's word).
Checked by hand only, not yet done: the AWT tray icon, its menu and the notifications on it.
Next: AC3 after Q353 (or AC4, which does not depend on it).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264, Q353. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
