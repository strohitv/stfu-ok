# BUG1: the tray icon does nothing on KDE Plasma (DEC X8, Q271, Q345; KB4 P3-P7)

The test list follows the answer to Q371.

## Cause (checked 2026-12-28 on KDE Plasma 6.8.3, Wayland session, Xwayland 24.1.14, JDK 25)
- A throw-away spike (never committed): a plain AWT TrayIcon with a PopupMenu, an ActionListener and a MouseListener
  that logs every event, as AwtAppTray builds it. AWT runs as XToolkit through Xwayland; SystemTray.isSupported is
  true; the icon appears in Plasma's tray through xembedsniproxy, which shows the XEmbed icon as a StatusNotifierItem
  ("JavaEmbeddedFrame") on the session bus.
- Plasma's own calls, sent by hand to that item over D-Bus (StatusNotifierItem.Activate = left click, ContextMenu =
  right click, Activate twice = double click): each call succeeds, but AWT gets no event at all (no press, no release,
  no click, no action, no popup). So the click is lost between xembedsniproxy and the XEmbed window under Wayland; the
  app's code is never reached. Nothing in stfu-ok can make xembedsniproxy deliver it.
- The control program uses the same AwtAppTray (stfu-desktop-tray), so it has the same bug.
- Not checked: a Plasma X11 session (no such session here). Notifications are not affected: on Linux they go through
  org.freedesktop.Notifications, not the tray.
