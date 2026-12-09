# Progress
Last session: 2026-12-09, step C8 done (tag step-C8), merged into main.
Q34a-h recorded (C8 test list answers). Q32 answered (b) but not built:
overflow rescans still count as misses (C6b code behaves as (a)).
UploadProgress(confirmedBytes, resumeHandle) replaces the byte-only progress;
StepRequest.resumeHandle; StepOutcome.SessionExpired. UploadRoutine stores
ResumeData per progress report (fingerprint from session start), publishes
UPLOAD_PROGRESS without handle, clears the handle on video success,
recovers busy jobs on first start (afterRestart), starts over on a changed
file or expired session (JobNotice on entry and view; not an attempt).
Cancel/reset clear handle, steps, video id and notice. toString of
StepRequest and UploadProgress hides the handle (architecture rule).
Queue persistence is still in memory only; no UploadPort in production yet.
Next by plan order: C6c (Q32 b fix), then C9 Bandwidth limit.
Last run: mvn clean verify green: 267 unit tests (248 testkit, 19 app), 10 ITs.
