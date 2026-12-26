# KB4 Window details: test list (owner: accepted; DEC Q263, X8, Q271, Q345 a, Q346 a)

## Proposals
- P1 Maximized at start: the main window (the JFrame starts maximized; un-maximizing gives today's initial size, limited
  to the screen, DEC R1) and the templates window (its Stage). The other windows stay as they are.
- P2 The queue entry's "Aktionen" button is centered vertically in the entry (Q346 a).
- P3 One tray icon for the whole app, from the start until the app ends, where a tray can be shown (P5) and the setting
  of P7 is off. It also carries the desktop notifications on Windows and macOS (today TrayNotifier adds a second icon
  of its own at the first notification). A click on the icon shows the main window. The menu (Q345 a): "Fenster anzeigen", "Alles starten / Alles stoppen",
  "Warteschlange starten / stoppen", "AutoUploader starten / stoppen", "Beenden"; its start and
  stop entries follow the run state as the Uploads menu does (KB2 P2); "Beenden" does what "Datei > Beenden" does
  (asks while uploads run, DEC Q226).
- P4 Closing the main window (not "Datei > Beenden", not the tray's "Beenden"):
  - with a tray icon that can be seen: the window hides and the app goes on, the first time with today's hint (DEC Q231);
  - without one (no tray, or the setting of P7 on): a question "Im Hintergrund weiterlaufen" / "Beenden"; the first
    is the default (nothing is lost), Esc keeps the window open; "Beenden" then does what "Datei > Beenden" does.
- P5 Q271 asked KB4 to look for a better test on Linux than SystemTray.isSupported. Result: AWT draws a tray icon on
  Linux only through the old X11 tray protocol (XEmbed), and SystemTray.isSupported checks exactly for such a tray
  (under Wayland through XWayland). GNOME without an extension answers false, so closing asks; KDE Plasma (through
  xembedsniproxy), Xfce, Cinnamon and MATE answer true and show the icon. A check for a StatusNotifier host over D-Bus
  would only help a tray that draws through D-Bus, which AWT cannot. So: SystemTray.isSupported, plus the setting
  for desktops that answer true but hide the icon.
- P6 The control program already has this (DEC X8, Q271 for PS9): its tray icon with a menu and its close behaviour.
  These parts move into a new shared module `stfu-desktop-tray` (package `ink.stroh.stfuok.tray`, JavaFX- and
  stfu-free, in the architecture rule of the shared modules) and both programs use it; a refactoring, the control
  program's tests move along unchanged in what they check.
- P7 The setting "Kein Tray-Symbol sichtbar" in stfu-ok's Einstellungen, group "Sprache" renamed "Oberfläche"
  ("Sprache" and the new check box), stored with the UI settings (UiSettings; done as the new key "ui.noVisibleTray" of their
  key/value table, so no column and no migration were needed); off by default; it takes effect at once (the icon goes or comes).

## Tests
- [x] 1 The templates window opens maximized (TemplatesDialogsTest).
- [x] 2 The main window opens maximized; un-maximized it has the initial size limited to the screen (SwingHostIT, with a
       display: Xvfb in CI).
- [x] 3 The queue entry's "Aktionen" button sits as Q346 decides (UploadItemTest, measured after layout).
- [x] 4 stfu-desktop-tray holds the moved tray and close classes with their tests; the control program uses them and
       its tests stay green; the architecture rule of the shared modules covers `tray`.
- [x] 5 stfu-ok's tray menu (a fake tray): the entries of Q345 in order, their texts and enabling following the run
       state and the channel (as the Uploads menu).
- [x] 6 Each tray entry calls what its menu entry calls (start/stop through the run controls, "Fenster anzeigen" shows
       the window, "Beenden" asks while uploads run like "Datei > Beenden").
- [x] 7 A click on the icon shows the main window.
- [x] 8 The icon is installed at the start only when the tray is supported and the setting is off; switching the
       setting removes or adds it at once.
- [x] 9 With a visible tray, closing the window hides it, the app goes on, the hint shows only the first time.
- [x] 10 Without a visible tray, closing asks; "Im Hintergrund weiterlaufen" (default) hides the window, "Beenden" quits
        like "Datei > Beenden", Esc keeps the window open.
- [x] 11 "Datei > Beenden" and the tray's "Beenden" never ask the background question (only the uploads question).
- [x] 12 On Windows and macOS the notifications use the app's tray icon (no second icon): the notifier gets it. Done in
        the wiring (DesktopConfiguration hands the app's AwtAppTray to SystemDesktopNotifications); the AWT icon itself is
        checked by hand like the existing tray (README), as AWT trays cannot run in the headless tests.
- [x] 13 UiSettings keeps "Kein Tray-Symbol sichtbar": core service test, repository contract tests for SQLite and
        PostgreSQL (a new key, no migration), the settings dialog's check box saves and loads it.
- [x] 14 Without a display or a tray nothing breaks: no icon, closing asks.
- [x] 15 Done: full build green (mvn -o clean install), architecture tests green, README updated (tray, closing,
        maximized windows, the setting), PLAN KB4 ticked, CI green on all jobs. CI: green on Windows and both Ubuntu jobs;
        the macOS job got no runner twice (cancelled, no step ran); merged without it on the owner's word (2026-12-26).
