# AC2c Main window and control program as JavaFX windows: test list (owner: accepted; DEC Q353 b, AC2b)

## Proposals
- P1 stfu-ok: a JavaFX host `StageHostFrame` (package `adapter.ui.host`) takes the place of `SwingHostFrame` behind
  the existing `HostFrame` seam, so MainWindow, MainShell and their tests keep their logic. It starts JavaFX itself
  (Platform.startup, or runLater when JavaFX already runs) and turns JavaFX's implicit exit off, so hiding the
  window keeps the app running (KB4 P4).
- P2 The window behaves as today: the title; it starts maximized (KB4 P1); un-maximized it is 1024 x 720, limited to
  the usable screen area (DEC R1), centered; closing is only reported (DEC Q134); hide; bring back (also when
  minimized, in front); a new title and content after a language switch (DEC X5); closed when the app ends. Size
  and position are still not stored (as today).
- P3 The taskbar progress: the shown Stage is attached by its title (AC2b).
- P4 Threads and the close dialogs: the close request now comes on the JavaFX thread. MainShell, and the control
  program's ControlShell, therefore work on the JavaFX thread (start and tray changes are handed there; a click on
  the AWT tray icon still hands over through "bring back"). The one-time hint and the close question become JavaFX
  dialogs instead of Swing's JOptionPane, with the same texts and buttons, so screen readers read them too (the goal
  of Q353). stfu-ok: "Im Hintergrund weiterlaufen" (default), "Beenden", "Abbrechen"; Esc keeps the window open
  (KB4 P4). Control program: "Im Hintergrund" (default), "Beenden"; Esc runs on in the background, as
  closing the Swing question did.
- P5 The control program: its window becomes a Stage too (`StageWindowHost` instead of `SwingWindowHost`), 1000 x 700,
  centered, not maximized (as today); it starts JavaFX itself; its view, tray icon, notices, the hidden start of the
  login start (autostart) and "show" of a second start stay.
- P6 Removed: SwingHostFrame, FxScale (only the JFXPanel needed it; a Stage scales by itself, fractional scales on
  Linux included), SwingWindowHost, SwingHostIT, FxScaleTest. javafx-swing leaves the main dependencies of both
  modules (stfu-adapter-ui keeps it for its tests, SnapshotSpikeTest uses SwingFXUtils). AWT stays for the tray, the
  desktop notifications, the macOS Dock (events, dock progress). CLAUDE.md's UI line loses "until step AC2c".
- P7 A new architecture rule keeps Swing out: no production class depends on `javax.swing` or `javafx.embed.swing`.
- P8 Real windows: `StageHostIT` takes the place of SwingHostIT in the CI step "desktop ui integration tests"
  (renamed, "real JavaFX windows") and under Xvfb on Linux; maximized is checked where the window system can
  maximize (Xvfb without a window manager cannot, as in KB4's test). Everything else headless.
- P9 By hand (owner, Windows 11): Narrator on the main window and the control program (Tab now reads the controls),
  the taskbar bar of AC2b, the tray icon and closing; a Windows test JAR as before. macOS and Linux by hand in AC5.

## Tests
- [x] 1 StageHostFrame shows a Stage with the title and the content; closing it only reports, the Stage stays open
       (headless JavaFX).
- [x] 2 Un-maximized size: 1024 x 720 limited to the usable area (InitialSizeTest moves to JavaFX's bounds type),
       centered on that area.
- [x] 3 The Stage starts maximized (headless: its maximized state; real window: StageHostIT).
- [x] 4 hide hides it; bring back shows it again, un-minimized and in front; replace gives the same Stage a new title
       and content; dispose closes it.
- [x] 5 The shown Stage's title goes to onShown once; the wiring hands it to the taskbar (`attach(title)`).
- [x] 6 JavaFX start: show starts JavaFX when it does not run and uses it when it does; implicit exit is off, so
       hiding the only window does not end JavaFX.
- [x] 7 MainShell on the JavaFX thread: its tests stay; the wiring hands start and tray changes to the JavaFX thread.
- [x] 8 stfu-ok's close dialogs in JavaFX: the hint's title and text; the question's text, its three buttons in
       order, "Im Hintergrund weiterlaufen" as default, Esc gives "stay" (headless dialog tests).
- [x] 9 The control program: StageWindowHost shows (also when minimized), brings to front and hides its Stage; its
       close dialogs in JavaFX ("Im Hintergrund" default, "Beenden", Esc gives background);
       ControlShellTest and ControlWindowTest stay.
- [x] 10 The control program's start (ControlUiStart, off in tests): its window size, the view in it, the hidden start
        are checked by hand (README checklist, as today).
- [x] 11 The architecture rule of P7 fails on a fixture that uses Swing and passes on the production code.
- [x] 12 Done: full build green, architecture tests green, README updated (host, threads, scaling), CLAUDE.md UI
        line, PLAN AC2c ticked, CI green (macOS rule of 2026-12-27); a Windows test JAR for the owner's check (P9).
        Full build: 2612 tests, 0 failures (8 Windows-only skipped). CI run 52163591036 green on Windows and both
        Ubuntu jobs; macOS got no runner (no step ran), accepted by the rule of 2026-12-27 (nothing macOS-specific; the
        macOS job of run 52162094683 was green, only StageHostIT's checks changed since). Deviations in StageHostIT:
        JavaFX reports a Stage maximized also under Xvfb without a window manager (CI run 52162094683), so its own
        state is checked; on X11 the title bar may be added to the requested height (KWin, 1 of 5 runs), allowed
        there, the exact request is checked headless. The owner's check (P9) is still open.
