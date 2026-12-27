# Progress
Last session: 2026-12-27: AC2b done (tag step-AC2b). Q353 answered (b): main window and control program become
JavaFX Stages (AC2b, AC2c); CLAUDE.md UI rule changed; new CLAUDE.md rule: a macOS job without a runner counts as
green when all other jobs are green and nothing is macOS-specific (owner 2026-12-27).
AC2b: the Windows taskbar progress calls the Windows taskbar interface (ITaskbarList3) through FFM (Win32,
NativeWindowsTaskbar) on the taskbar-progress thread; the window is found once by its title (NativeWindowFinder);
no java.awt on that path; the Swing host is already attached by its title. Windows-only ITs (WindowsTaskbarIT,
WindowsTaskbarContractIT) run in a new step of the Windows CI job. Windows answers success for an unknown window.
Not checked by hand yet: the visible bar on a Windows taskbar (test JAR: stfu-app/target/stfu-ok-windows-test.jar,
built by swapping the Windows JavaFX JARs into the app JAR; JavaFX in Maven picks the build OS); the AWT tray (KB4).
Next: AC2c (main window and control program as JavaFX Stages, attach the Stage by its title); AC4 does not depend
on it.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
