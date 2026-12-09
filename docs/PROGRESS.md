# Progress
Last session: 2026-12-09, step C17 done (tag step-C17), after C16.
C17 (DEC Q1, Q56-Q60): ManualUploadPort / ManualUploadService for the
add-videos dialog: prepare (nearest directory's template, else the empty
default; grouped and sorted; duplicate marks; missing files reported),
applyTemplate, confirm (given order, all or nothing, suggestions saved),
discard (no cleanup). One publish schedule per template per dialog
session; the session ends when no draft is left. Drafts live in memory.
SearchOrder.comparator now shared with the DirectoryScanner.
QueuePort.editDetails takes notification settings; QueueEntryView shows
them (Q60).
Not yet: per-video notifySubscribers/autoLevels/stabilize (E4 fields).
Next by plan order: - [ ] **C18 Updater use cases**
Last run: mvn clean verify green: 459 unit tests (440 testkit, 19 app), 15 ITs.
