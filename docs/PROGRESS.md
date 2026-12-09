# Progress
Last session: 2026-12-09, step C6c done (tag step-C6c), after C8 (step-C8).
Q32 (b) built: overflow rescan misses are counted (missCounts) but never
switch to polling; safety and resume rescans still do (Rescan enum).
UploadProgress(confirmedBytes, resumeHandle) replaces the byte-only progress;
StepRequest.resumeHandle; StepOutcome.SessionExpired. UploadRoutine stores
ResumeData per progress report (fingerprint from session start), publishes
UPLOAD_PROGRESS without handle, clears the handle on video success,
recovers busy jobs on first start (afterRestart), starts over on a changed
file or expired session (JobNotice on entry and view; not an attempt).
Cancel/reset clear handle, steps, video id and notice. toString of
StepRequest and UploadProgress hides the handle (architecture rule).
Queue persistence is still in memory only; no UploadPort in production yet.
Next by plan order: C9 Bandwidth limit.
Last run: mvn clean verify green: 268 unit tests (249 testkit, 19 app), 10 ITs.
