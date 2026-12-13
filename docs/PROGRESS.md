# Progress
Last session: 2026-12-13, step E12 done (test list accepted, DEC H1-H8), tagged step-E12.
Next: E12b custom end actions once Q114-Q121 are answered, else E13 Updater adapters.
E12: new module stfu-adapter-system: SystemEndActions (close the program
via ApplicationExit on its own thread; shutdown chosen by ShutdownChoice:
Windows shutdown.exe /s /t 0, macOS osascript System Events, Linux logind
CanPowerOff/PowerOff(false), else Failed) and ProcessHandleWatcher.
Beans systemEndActions, processHandleWatcher, applicationExit (fakes
@Primary in tests). No test ever shuts down; manual checklist in README.
G3 must add NSAppleEventsUsageDescription to the macOS Info.plist.
CI: new step runs Process*IT and LogindSystemBusIT on Windows and macOS
(not seen yet). Windows ACL temp-dir fix merged (fix/windows-acl-temp-cleanup).
Seen on Linux only (logind answered "yes" here).
mvn clean verify green: 19 test runs, 1197 tests, 0 failures, 0 skipped.
