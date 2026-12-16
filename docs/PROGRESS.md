# Progress
Last session: 2026-12-16, step F2b done (tagged step-F2b); F3 blocked [!], no code.
Next: F3 waits for answers Q145-Q153 in docs/QUESTIONS.md (split, menu, sign-in, settings port).
Core: QueueEntry.position (repository-assigned, migration V6, old rows
position = id); new entries and entries moved back from the archive go to the end.
QueueRepository.neighbour(id, up) and swapOrder(a, b) (version-checked,
one transaction). QueuePort.move(MoveQueueEntry(id, version, UP/DOWN)),
CONTROL_QUEUE; errors QUEUE_ENTRY_AT_START / QUEUE_ENTRY_AT_END (DEC N6),
race -> VERSION_CONFLICT; both entries publish QUEUE_ENTRY_CHANGED.
QueueEntryView.position. Upload routine follows the order (query by position).
UI: list sorted by position; ItemAction MOVE_UP/MOVE_DOWN offered except
first/last; menu "Nach oben schieben" / "Nach unten schieben".
Schema guards now expect version 6 (BackupBeforeMigrationTest, HeadlessStartupIT).
Not done: no manual run of the window this step.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
