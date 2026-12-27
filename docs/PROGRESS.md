# Progress
Last session: 2026-12-27: AC2b and AC2c done (tags step-AC2b, step-AC2c). Q353 answered (b).
AC2b: the Windows taskbar progress calls ITaskbarList3 through FFM on the taskbar-progress thread; the window is
found once by its title. AC2c: both windows are JavaFX Stages (StageHostFrame, StageWindowHost), JavaFX started by
the programs (FxStart, stfu-ui-keys) with implicit exit off; MainShell/ControlShell on the JavaFX thread; close hint
and question as JavaFX dialogs (Questions.choice); Swing, FxScale, javafx-swing (main) removed; rule noSwing.
CLAUDE.md: JavaFX windows only; a macOS job without a runner counts as green if nothing is macOS-specific.
Not checked by hand yet (owner, Windows 11): Narrator on both windows, the taskbar bar, tray and closing. Test JARs:
stfu-app/target/stfu-ok-windows-test.jar, stfu-ok-playlistservice-control/target/...-control-windows-test.jar
(Windows JavaFX JARs swapped in; Maven's JavaFX picks the build OS). Also open: the AWT tray check (KB4); macOS and
Linux window checks in AC5.
Next: AC3 (spoken names and announcements; test list gate) or AC4.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
