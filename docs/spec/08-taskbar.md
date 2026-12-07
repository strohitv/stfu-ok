## Taskbar progress
Show the upload progress on the application's taskbar, dock or launcher icon
on Windows, macOS and Linux, wherever the platform supports it. Take the
behavior of the old app from the C# source if it shows taskbar progress.

- Port: an outbound port (for example TaskbarProgress) in the core, using only
  simple types: set overall progress (0.0 to 1.0), set state (none, normal,
  indeterminate, paused, error) and clear. No UI types in the port.
- Application service: a small service in the application layer subscribes to
  the event port and decides what is shown. Propose how to compute the overall
  progress across all active and queued uploads (for example confirmed bytes
  divided by total bytes). Show the state "error" when an upload fails or
  needs attention, "paused" when paused, and clear the indicator when nothing
  is left. Updates are throttled (for example a few per second).
- Adapters, one per platform, chosen at startup, plus a no-op fallback:
  - Capabilities are checked at runtime. A missing or failing taskbar feature
    must never throw into the core and never affect uploads.
  - Windows: taskbar progress belongs to a window. The Swing host window is a
    java.awt.Window, so the window-level methods of java.awt.Taskbar (progress
    value and progress state) should be usable. Verify support in the JDK
    version you chose. Call them on the AWT event thread. If that does not
    work, compare a native alternative through the Foreign Function & Memory
    API (the ITaskbarList3 interface), behind the same port.
  - macOS: the dock icon progress through java.awt.Taskbar. There is a
    reported JDK problem where dock progress does not appear in apps packaged
    with jpackage (for example JDK-8300037). Check the current status, test in
    the packaged app, and describe a workaround if needed. Also check that
    mixing AWT and JavaFX behaves correctly on macOS.
  - Linux: there is no single standard. My understanding, which you must
    VERIFY: the Unity Launcher API over D-Bus (the
    com.canonical.Unity.LauncherAPI interface) is shown by KDE Plasma's task
    manager and by some docks (for example the Ubuntu dock and Dash to Dock),
    but not by stock GNOME Shell. The launcher entry usually has to match the
    application's .desktop file. Check whether java.awt.Taskbar covers Linux
    in your JDK version. If not, implement the D-Bus signal in an adapter and
    compare the options (a D-Bus library for Java, the Foreign Function &
    Memory API, or calling an external tool), and justify any dependency. If
    no session bus is available, degrade to the no-op adapter.
- The in-window progress indicators always stay, so users on desktops without
  taskbar support still see progress.
- Run modes: the taskbar adapters are only active in the desktop run mode and
  must not initialize Swing or JavaFX in any other mode. In the headless
  modes, use the no-op adapter (or a terminal-based one later). Taskbar
  progress always shows the uploads of the local machine only.
- Tests:
  - Core and application service: use a fake TaskbarProgress to test progress
    calculation, state changes, throttling and clearing when uploads finish or
    fail.
  - Contract tests for every adapter: calls must never throw when the feature
    is unsupported.
  - Provide a manual verification checklist (README) for the packaged builds
    on Windows, macOS, KDE Plasma and GNOME (with and without a dock
    extension), because this cannot be fully automated.

