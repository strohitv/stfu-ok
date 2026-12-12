# Progress
Last session: 2026-12-12, step E10 done (test list accepted, DEC F1-F8, no split), tagged step-E10.
Next: E11 Taskbar adapters (Gate: test list).
E10: package adapter.filesystem.watch: NativeDirectoryChangeSource.forOs
selects inotify / ReadDirectoryChangesW (JDK WatchService, parent watched
for a rename of the root) or FSEvents (own FFM binding), else Failed.
Bean nativeDirectoryChangeSource on the core executor (test fake @Primary).
Seen on Linux only. CHECK the first CI run: Windows (FILE_TREE, parent
watch, deny ACL from E9) and especially macOS FSEvents (FFM code written
blind; contract and NativeSafetyRescanIT must pass there).
App JAR has no Enable-Native-Access manifest attribute yet (packaging, G).
Still open: PathRules, SchedulerPort beans; refresh at start not wired.
mvn clean verify green (unit 555+89+5+6+7+40+49+129+20+28, IT 16+68+7+38+4+38).
