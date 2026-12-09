# Progress
Last session: 2026-12-09, C14 blocked [!] on step/c14-notifications-core:
Q49 open in QUESTIONS.md (no code yet); C13b done before (tag step-C13b).
C13 (DEC Q47): RunControlPort/RunControlService (start queue or
AutoUploader, stop, finish-then-stop, cancel end action, programs, start
times, status); outbound EndActionPort and ProcessWatcherPort with testkit
fakes (wired as fakes in the test context only, like UploadPort);
UploadRoutine.finishThenStop; WatchPathRepository.findAll; events
RUN_STATE_CHANGED and END_ACTION_PENDING; error NO_ACTIVE_DIRECTORY.
Outbound file operation result renamed to FileOperation (was FileChange).
C13b (DEC Q48): a job whose file is missing at its turn becomes ERROR
(JobError.VIDEO_FILE_MISSING); it no longer holds back the end of a run.
Queue persistence still in memory; no production adapters for upload,
scripts, end actions, processes. Next: C14 once Q49 is answered.
Last run: mvn clean verify green: 395 unit tests (376 testkit, 19 app), 12 ITs.
