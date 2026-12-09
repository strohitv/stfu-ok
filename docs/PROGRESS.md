# Progress
Last session: 2026-12-09, step C13 done (tag step-C13), after C12.
C13 (DEC Q47): RunControlPort/RunControlService (start queue or
AutoUploader, stop, finish-then-stop, cancel end action, programs, start
times, status); outbound EndActionPort and ProcessWatcherPort with testkit
fakes (wired as fakes in the test context only, like UploadPort);
UploadRoutine.finishThenStop; WatchPathRepository.findAll; events
RUN_STATE_CHANGED and END_ACTION_PENDING; error NO_ACTIVE_DIRECTORY.
Outbound file operation result renamed to FileOperation (was FileChange).
Open point (not asked yet): a NOT_STARTED job whose file is missing holds
the end of a run forever (old rule "no job NotStarted"); ask if it matters.
Queue persistence still in memory; no production adapters for upload,
scripts, end actions, processes. Next by plan order: C14 Notifications core.
Last run: mvn clean verify green: 393 unit tests (374 testkit, 19 app), 12 ITs.
