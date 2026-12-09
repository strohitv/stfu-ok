# Progress
Last session: 2026-12-09, step C12 done (tag step-C12), after C11.
C12 (DEC Q43-Q46): QueueEntry.moveTarget set when queued (AutoUploader: the
finding directory; else the nearest directory of the account) and
QueueEntry.runsCleanup (false for entries moved back with their template).
UploadRoutine.complete: PostUploadActions (cleanup script, then
MoveAfterUpload), archive with the final path, then one
QUEUE_ENTRY_COMPLETED event per job (for C13 end actions, C14 notifications).
FileSystemPort gained move (never overwrites) and createDirectory.
Persistence later must store moveTarget and runsCleanup on queue entries;
a real FileSystemPort adapter must pass the new contract tests.
Queue persistence still in memory; no UploadPort or ScriptPort in production.
Next by plan order: C13 Run control.
Last run: mvn clean verify green: 362 unit tests (343 testkit, 19 app), 11 ITs.
