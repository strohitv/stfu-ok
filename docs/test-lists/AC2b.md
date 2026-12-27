# AC2b Taskbar progress on a JavaFX window: test list (owner: accepted; spec/08, DEC G2, Q353 b)

## Proposals
- P1 The native call: the Windows taskbar interface (ITaskbarList3: SetProgressValue, SetProgressState) through the
  JDK's foreign function API, which spec/08 names as the alternative to java.awt.Taskbar. It lives in
  stfu-adapter-desktop (package `taskbar`); no new dependency, no java.awt and no JavaFX in the Windows path.
- P2 Which window: found by its title among the visible top-level windows of this process (the Win32 calls
  FindWindowExW, GetWindowThreadProcessId, IsWindowVisible), once, when the window is shown (`attach(title)`); a
  later title change does not matter. This works for today's Swing JFrame and for the Stage of AC2c alike.
  Alternative (b): the window handle from JavaFX's internal classes (com.sun.glass); it may break with any JavaFX
  update and is not public API. Recommendation: (a).
- P3 The thread: the calls run on the bean's existing single "taskbar-progress" thread, which starts COM once
  (single-threaded apartment), creates the taskbar object once and releases it at the end. DEC G2's "AWT event
  thread" becomes this thread; the rest of G2 (keep the last value and state until a window is attached, NONE and
  clear give "off", the other states 1:1) stays.
- P4 AC2b already switches the app on Windows: the Swing host (the main window until AC2c) is attached by its title
  and uses the new path; `AwtWindowTaskbar` and the AWT feature check for Windows go away. AC2c then only attaches
  the Stage. Alternative (b): keep AWT until AC2c and leave the new path unused until then. Recommendation: (a), so
  the new path is tried in the real app now.
- P5 The choice on Windows (DEC G5): desktop run mode and not headless gives the window progress without asking
  AWT. If COM or the taskbar object cannot be started, that is logged once (G6) and nothing is shown.
- P6 Tests of the native part run on Windows only: `WindowsTaskbarIT` with `@EnabledOnOs(OS.WINDOWS)` (JUnit reports
  it as skipped elsewhere). It opens a plain native window of its own (no AWT, no JavaFX). The Windows CI job gets a
  step "taskbar integration tests" (`verify -pl stfu-adapter-desktop -Dit.test=Windows*IT`). The module's tests get
  `--enable-native-access=ALL-UNNAMED` as stfu-adapter-filesystem has.
- P7 By hand: Windows cannot tell a program what its taskbar button shows, so the visible bar is checked by the owner
  on Windows 11 with a test JAR (like the Narrator check), following the README checklist (DEC G8).

## Tests
- [x] 1 Refactoring: WindowsTaskbarProgress no longer uses java.awt.Taskbar.State but its own state type with the
       Windows flags (off 0, indeterminate 1, normal 2, error 4, paused 8); the existing WindowsTaskbarProgressTest
       checks the same behaviour.
- [x] 2 `attach(title)` asks a window finder once with that title; when no window is found nothing is shown and
       that is logged once; the last value and state still wait for a later attach (fake finder and taskbar).
- [x] 3 TaskbarChoice: Windows in the desktop run mode, not headless, gives Window without asking AWT; the other
       systems and the no-op cases do not change.
- [x] 4 SystemTaskbarProgress with the Window choice on a system where the native setup fails (Linux, macOS in the
       tests) never throws, and logs the failure once (TaskbarProgressContract).
- [x] 5 Windows only: the finder finds the test's own visible window by its title; a title no window has gives none;
       a hidden window with that title is not found.
- [x] 6 Windows only: value and every state on the test window: the taskbar interface answers success for each call.
- [x] 7 Windows only: an invalid window handle is an error answer, which becomes a guarded failure (never throws).
       Deviation, seen in CI run 52150761965: Windows answers success for a window that does not exist, so the IT
       now checks that it is accepted without an error; that an error answer throws with the call's name and code is
       checked by Win32CheckTest, and that a throwing call is guarded by the existing unit and contract tests.
- [x] 8 Windows only: TaskbarProgressContract for the native adapter on the test window.
- [x] 9 At the end the taskbar object is released and COM ended on its thread, also after a failure.
- [x] 10 Wiring: the Swing host's shown window is attached by its title (UiConfiguration); HeadlessStartupIT still
       chooses None.
- [x] 11 Done: full build green, architecture tests green, README updated (taskbar adapters, native access, the
       checklist), PLAN AC2b ticked, CI green on all jobs including the new Windows step; a Windows test JAR for the
       owner's check (P7). Full build: 2596 tests, 0 failures (8 Windows-only skipped on Linux). CI run 52152753199
       green on Windows (with the new step) and both Ubuntu jobs; the macOS job got no runner twice (no step ran),
       merged without it on the owner's word (2026-12-27). The owner's check of the visible bar is still open.
