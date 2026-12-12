# Progress
Last session: 2026-12-12, step E8 done, merged, tagged step-E8.
Next: E9 Polling directory source.
E8 (accepted test list E1-E5 in DECISIONS.md): new module
stfu-adapter-desktop. DesktopChoice at startup: headless -> no-op; Windows
and macOS -> AWT tray icon (added at first notification, drawn 16x16 "S");
Linux -> D-Bus org.freedesktop.Notifications (own unshared connection,
10 s, markup escaped only with "body-markup"). show() returns at once,
failures logged at WARNING; close waits 5 s. Launcher sets
java.awt.headless=false unless -D given. DBusNotificationsIT uses
dbus-java's embedded daemon (no popups). Real tray untested: README
manual checklist (Windows, macOS, Linux desktops) still to be run.
Still open: the refresh at start for every account (playlists, categories,
languages) is not wired. Tag step-E8 is on the merge; tick fixed after it.
mvn clean verify green (unit 555+89+5+6+7+38+49+129+20+28, IT 68+7+4+36).
