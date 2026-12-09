# Progress
Last session: 2026-12-09, C9 blocked [!]: Q35-Q38 open in QUESTIONS.md.
Before that: C6c done (tag step-C6c), after C8 (step-C8).
Q32 (b) built: overflow rescan misses are counted (missCounts) but never
switch to polling; safety and resume rescans still do (Rescan enum).
UploadProgress(confirmedBytes, resumeHandle) replaces the byte-only progress;
StepRequest.resumeHandle; StepOutcome.SessionExpired. UploadRoutine stores
ResumeData per progress report (fingerprint from session start), publishes
UPLOAD_PROGRESS without handle, clears the handle on video success,
recovers busy jobs on first start (afterRestart), starts over on a changed
file or expired session (JobNotice on entry and view; not an attempt).
Cancel/reset clear handle, steps, video id and notice; toStrings hide it.
Queue persistence is still in memory only; no UploadPort in production yet.
Next: C9 on branch step/c9-bandwidth-limit once Q35-Q38 are answered.
Last run: mvn clean verify green: 268 unit tests (249 testkit, 19 app), 10 ITs.
