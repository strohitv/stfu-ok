# Progress
Last session: 2026-12-08, step C3a done (tag step-C3a), merged into main.
C3 was split (DEC Q22h): C3a queue and job states (done), C3b archive (next).
Domain: JobState (old states + INTERRUPTED; ERROR = needs attention, Q22a),
QueueEntry (id, version, state, skipped, ResumeData), afterRestart (busy ->
INTERRUPTED), QueueCommand + execute (pause, continue, cancel, retry, skip,
unskip, reset; null = not allowed), readyForUpload. ResumeData hides handle.
QueuePort/QueueService: idempotent enqueue by exact path, paged list (1..500),
commands and remove with expected version (VERSION_CONFLICT, category
CONFLICT), events QUEUE_ENTRY_ADDED/_CHANGED/_REMOVED, uploadCandidates.
Ports: QueueRepository (version-checked update), minimal TemplateRepository;
fakes + contract tests. Queue port wired and protected in stfu-app.
Open: Q23 (where manual archive entries go, not blocking). Repository remove
has no version check of its own (service checks before removing).
Last run: mvn clean verify green: 91 unit tests (72 testkit, 19 app), 7 ITs.
