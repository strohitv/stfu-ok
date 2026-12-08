# Progress
Last session: 2026-12-09, step C5b done (tag step-C5b), merged into main.
Q30a-g recorded in DECISIONS.md (C5b test list answers).
AutoUploaderSettings: stability 5 s (min 1 s), ignore list in filter syntax.
FileSystemPort.canOpenForWriting; SchedulerPort + ManualScheduler (test clock).
Readiness: unchanged size/mtime for the period and writable, else checked
again; old-enough files ready at once (Q30b); duplicates rechecked at queue.
Scanner skips hidden files and the ignore list; accepts() applies scan rules
to watcher paths, hidden subdirectories only with search hidden.
AutoUploaderService.start/stop/fileChanged(FileChange): one pending check
per waiting file, delete drops, move follows, modified after queue ignored.
Not thread-safe yet: the watcher and scheduler adapters must call it from
one thread, or the adapter step must add locking (open point for adapters).
Production context lacks FileSystemPort, PathRules, SchedulerPort beans.
Open questions: none. Next by plan order: C6.
Last run: mvn clean verify green: 187 unit tests (168 testkit, 19 app), 9 ITs.
