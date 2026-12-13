# F2b Queue order: proposed test list (waits for the owner's OK)

Today the queue order is the entry id (JdbcQueueRepository: ORDER BY id).

## Proposals
- P-a Order is a stored position per entry, not part of QueueEntry's
  details: migration V6 (SQLite, PostgreSQL) adds upload_job.position,
  filled with the id; a new entry goes to the end (highest position + 1),
  also one moved back from the archive.
- P-b QueueRepository gets `neighbour(id, up)` (the entry before or after in
  queue order) and `swapOrder(a, b)` (both positions in one transaction,
  both versions + 1).
- P-c QueuePort.move(caller, MoveQueueEntry(entryId, expectedVersion,
  direction UP / DOWN)), Permission CONTROL_QUEUE; a version conflict as
  usual; the first entry up or the last down gives the new error code
  QUEUE_ENTRY_AT_END (INVALID_INPUT, German "Der Eintrag steht schon ganz
  oben." / "... ganz unten.", one key with the direction as parameter).
- P-d QueueEntryView gets `position`; both moved entries publish
  QUEUE_ENTRY_CHANGED; the UI keeps its list sorted by position.
- P-e Whether moving is possible is shown by the UI from the list (first
  item: no "Nach oben schieben", last: no "Nach unten schieben"); the core
  still refuses (P-c).

## Core (testkit tests)
- K1 entries are listed in position order; a new entry goes to the end
- K2 move UP swaps the entry with the one before it; DOWN with the one
  after; both versions grow; both get QUEUE_ENTRY_CHANGED
- K3 the first entry cannot move up, the last not down (QUEUE_ENTRY_AT_END)
- K4 an outdated version gives VERSION_CONFLICT; an unknown id
  QUEUE_ENTRY_NOT_FOUND
- K5 the upload routine takes the next job in the new order
- K6 an entry moved back from the archive goes to the end
- K7 QueueEntryView shows the position

## Storage (QueueRepositoryContract, SQLite and PostgreSQL)
- S1 query returns position order; add appends
- S2 neighbour before and after, none at the ends, across accounts and
  filters (the whole queue)
- S3 swapOrder swaps both positions and raises both versions
- S4 migration V6 keeps today's order (position = id); schema version 6
  in the guard tests

## UI (stfu-adapter-ui)
- U1 the list keeps its items sorted by position (after load and after
  CHANGED events)
- U2 ItemAction gets MOVE_UP and MOVE_DOWN, offered except for the first
  (up) and last (down) item, updated when the list changes
- U3 the menu entries "Nach oben schieben" / "Nach unten schieben" (old
  texts, analysis/02 C2) call QueuePort.move with id and shown version;
  a refusal reloads and shows the German error like the other actions
- U4 the pseudo-locale and i18n checks stay green; README section updated
