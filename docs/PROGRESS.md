# Progress
Last session: 2026-12-13, step E11 done (test list accepted, DEC G1-G8), tagged step-E11.
Next: E12 System power and process watcher adapters (Gate: test list).
E11: package adapter.desktop.taskbar: TaskbarChoice picks Windows window
progress / macOS dock (java.awt.Taskbar, on the event thread) or the Linux
Unity LauncherEntry signal (own dbus-java connection), else no-op.
Bean systemTaskbarProgress (fake @Primary in tests); property
stfu.taskbar.desktop-file (default stfu-ok.desktop, G2 must install it with
StartupWMClass). F1 must call SystemTaskbarProgress.attach(hostWindow).
JDK-8300037 workaround (icon set again) to check in the packaged macOS
build (G3); manual checklist in README "Taskbar adapters".
Seen on Linux only; AWT paths have no automated test on a real taskbar.
E10 CI on Windows/macOS: not checked by me this session.
mvn clean verify green: 17 test runs, 1161 tests, 0 failures, 0 skipped.
