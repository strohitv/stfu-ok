# BUG1a StatusNotifierItem tray icon on Linux: test list (DEC Q371 a, X8, Q271; cause: BUG1.md)

## Proposals
- P1 Scope: the icon and its click. The menu comes with BUG1b (com.canonical.dbusmenu); until then a right click on
  the StatusNotifierItem does nothing on Plasma (it does nothing there today either).
- P2 A class `SniAppTray` (an [AppTray]) in stfu-desktop-tray, package `ink.stroh.stfuok.tray`, on dbus-java 5.2.2
  (the app's version, DEC Q88), now a direct dependency of the module; its own unshared session bus connection,
  closed by `remove`. The module stays JavaFX- and stfu-free (architecture rule of the shared modules).
- P3 Registration as the StatusNotifierItem specification says: the bus name `org.kde.StatusNotifierItem-<pid>-<n>`,
  the object `/StatusNotifierItem`, then `RegisterStatusNotifierItem(<bus name>)` at `org.kde.StatusNotifierWatcher`
  `/StatusNotifierWatcher`. Its properties (org.freedesktop.DBus.Properties Get and GetAll): Category
  "ApplicationStatus", Id (the program: "stfu-ok", "stfu-ok-playlistservice-control"), Title and ToolTip (the tooltip
  of `install`, as today), Status "Active", IconName "" and IconPixmap (the icon of AwtTray.icon(), as ARGB32 in
  network byte order, in the sizes 16, 22, 24, 32 and 48), ItemIsMenu false. No Menu property until BUG1b.
- P4 `Activate` (a left click) calls `onOpen`: one click shows the window (AWT on Linux needed a double click).
  `SecondaryActivate` (middle click), `ContextMenu` (until BUG1b) and `Scroll` do nothing.
- P5 When the watcher goes and comes back (Plasma's panel restarts), the item registers again (NameOwnerChanged of
  `org.kde.StatusNotifierWatcher` with a new owner).
- P6 Which tray: a class `SystemAppTray` (an [AppTray], the one both programs get) picks once at `install`: on Linux
  the StatusNotifierItem when the session bus has the watcher and its `IsStatusNotifierHostRegistered` is true; else
  the AWT tray when `SystemTray.isSupported` (as today); else none. Windows and macOS: AWT, unchanged.
- P7 The visible-tray check (Q271) asks the tray: `AppTray.install` already says whether an icon is shown; stfu-ok's
  MainShell keeps using that, and the control program, which today checks `SystemTray.isSupported` in its close
  behaviour, uses it too (closing asks when no icon is shown).
- P8 Notices stay as they are: on Windows and macOS through the AWT icon (DesktopConfiguration hands the inner
  AwtAppTray to the notifications), on Linux through org.freedesktop.Notifications.
- P9 Not in BUG1a (say if you want it): the app starts before Plasma's panel (autostart at login), finds no watcher,
  and then uses AWT or no tray; it does not watch for a watcher that appears later.
- P10 Contract tests: AppTray has two real implementations, but AWT's tray cannot run in headless tests (KB4 item 12),
  so only `SniAppTray` gets the integration tests below; AWT stays checked by hand (README).

## Tests
- [x] 1 `install` registers the item at a fake watcher on a private embedded D-Bus daemon (like LauncherEntryIT):
      the watcher gets the bus name `org.kde.StatusNotifierItem-<pid>-1`; a fake host reads Category, Id, Title,
      Status, ToolTip, ItemIsMenu and IconPixmap (five sizes, the first pixel's ARGB bytes in network order) through
      org.freedesktop.DBus.Properties, one by one and with GetAll (SniAppTrayIT).
- [x] 2 `Activate` calls `onOpen` once; `SecondaryActivate`, `ContextMenu` and `Scroll` call nothing and answer
      without an error.
- [x] 3 `remove` gives up the bus name and closes the connection (the watcher sees the name go); `install` after
      `remove` registers again (the setting "Kein Tray-Symbol sichtbar" switched off and on).
- [x] 4 The watcher leaves the bus and a new one comes: the item registers at the new one.
- [x] 5 `install` answers false and leaves no connection open when the bus has no watcher, when the watcher has no
      host registered, and when there is no session bus.
- [x] 6 `SystemAppTray` (unit, with fake trays and a fake probe): Linux with a host: the StatusNotifierItem; Linux
      without one: AWT when supported, else none (`install` false); Windows and macOS: AWT; `refreshMenu` and
      `remove` go to the tray that was picked.
- [x] 7 Both programs are wired to `SystemAppTray` (stfu-ok's UiConfiguration and DesktopConfiguration, the control
      program's ControlUiStart); the control program's closing asks when `install` gave false (ControlShellTest),
      no longer when `SystemTray.isSupported` is false.
- [x] 8 The architecture tests pass: stfu-desktop-tray stays JavaFX- and stfu-free.
- [ ] 9 By hand (owner, Plasma 6.8 Wayland): both programs show their icon; one left click shows the window; after
      `plasmashell --replace` the icon comes back. If at hand: a Plasma X11 session, GNOME with the AppIndicator
      extension. Owner 2026-12-28: one left click opens the window; the right click shows no menu yet (BUG1b);
      both programs and `plasmashell --replace` not reported yet. Opus checked 2026-12-28 on Plasma 6.8.3 Wayland with a throw-away program (never
      committed): the real watcher lists the item, and Plasma's left-click call (Activate, sent over D-Bus, not a
      real click) reaches onOpen.
- [x] 10 Done: full build green, CI green (macOS had no runner, owner rule 2026-12-27), README (the tray on Linux: StatusNotifierItem, GNOME needs
       the AppIndicator extension, one click opens, the menu comes with BUG1b), PLAN BUG1a ticked.
