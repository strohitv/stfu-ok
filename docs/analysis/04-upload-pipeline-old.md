# 04 Upload pipeline, retry, quota, throttling, resume (step A4)

Source: legacy-csharp/ (read-only). Paths relative to it; Up =
STFU.Lib.Youtube/Upload, Steps = Up/Steps. The HTTP calls (Y6-Y11) are in
03-youtube-old.md. Everything here comes from reading the code; the old app
was not run. Statements marked "(reading)" follow from the code paths but
could not be confirmed by execution; characterization tests in later steps
must treat them as expected legacy behavior only where the owner keeps them.

## 1. Pipeline, states, retry, quota, throttling, editing

### 1.1 Objects

- YoutubeUploader (STFU.Lib.Youtube/YoutubeUploader.cs): the queue runner.
  Holds the job list, an UploaderState (NotRunning, Waiting, CancelPending,
  Uploading), `MaxSimultaneousUploads` (default 1, never changed anywhere,
  no UI), `StopAfterCompleting` (main app: false, so the uploader waits for
  new jobs), `RemoveCompletedJobs` (main app: false).
- YoutubeJob (Up/YoutubeJob.cs): video, account, JobState, Error,
  NotificationSettings, UploadStatus, ShouldBeSkipped, and one JobUploader.
- JobUploader (Up/JobUploader.cs): a queue of steps for one job.
- Steps: each pipeline step is wrapped as `RetryingUploadStep<T>`; the inner
  step runs on a thread-pool task (AbstractUploadStep.RunAsync).
- UploadStatus (STFU.Lib.Youtube.Interfaces/Model/UploadStatus.cs): progress,
  speed, started/finished, durations, UploadAddress, LastByte, current step,
  QuotaReached and WaitTime (both not persisted).

### 1.2 Steps and order

JobUploader.Run builds the pipeline when it is empty (JobUploader.cs:60-64):

1. VideoUploadStep (Y6-Y8)
2. ThumbnailUploadStep (Y9; skipped as success when the file is missing)
3. ChangeVideoDetailsStep (Y11; always, see 03 section 3.4)
4. AddToPlaylistStep (Y10; skipped as success when off or no playlist id)
5. SendToPlaylistServiceStep (only when configured; plain `http://host:port`
   with basic auth, creates or updates a task with `addAt` = publishAt for
   private scheduled videos, else now + 5 minutes). Disabled in v1 (ADD 5).

A step's success dequeues and starts the next; after the last one the job
becomes Successful and `UploadCompletedAction` fires (move file, cleanup
script: A5/A6). ADD 5 lists the order video, thumbnail, playlist, playlist
service, details; the code runs details before playlist and playlist
service (difference to note, order matters little).

### 1.3 Job states and transitions

JobState: NotStarted, Initializing (never used), Running, Successful, Error,
Canceled, Paused, Broke, QuotaReached. Step states (UploadStepState):
NotStarted, Running, Successful, Broke, Error, QuotaReached.
"Started" = Running, Paused, Broke, QuotaReached (JobStateExtension).

| Trigger | Effect |
|---|---|
| step Running / Broke / QuotaReached / Error | job state follows (JobUploader.RunningStepStateChanged) |
| last step successful | Successful, completion actions |
| C2 "Starten" | `Reset()` (steps cleared, NotStarted) then `Run()`; the status (session address) is kept, so a broken job resumes |
| C2 "Pausieren" | cancels the running step (aborts the HTTP request), Paused; status kept |
| C2 "Fortsetzen" | re-runs the same retrying step (or the whole pipeline if none), Running |
| C2 "Abbrechen" | steps cleared, UploadStatus replaced by a new one (session address lost), Canceled |
| C2 "Zurücksetzen" | steps cleared, UploadStatus.Reset (address, LastByte, times cleared), NotStarted |
| C2 "Überspringen" | ShouldBeSkipped; the runner does not pick the job |
| C2 "Aus der Liste entfernen" | steps cleared, removed from the queue |
| queue "Abbrechen!" (CancelAll) | CancelPending, every started job gets Cancel (session addresses lost) |
| app close | Successful jobs move to the archive; Running jobs get `Reset()` (status kept); everything is saved |

The Error object (YoutubeError with FailureReason) is never created in the
compiled code; `Error` is always null, so the UserUploadLimitExceeded stop
(YoutubeUploader.cs:430) and the error text in C2 never trigger (reading).

### 1.4 Queue runner and parallelism

- StartJobs (YoutubeUploader.cs:326-386) starts NotStarted, not skipped jobs
  whose file exists, in queue order, while the number of started jobs is
  below MaxSimultaneousUploads (1). So uploads run strictly one at a time.
  The answer to "parallel jobs?" is: designed for it, never enabled.
- Before starting a job it loops until the file can be opened for writing
  (append) without any delay between tries (busy loop, :348-363). This is the
  only "file ready" check; it happens at upload start, not when the file is
  queued (corrects LF 5 partly; A5 covers the watcher side).
- A job that ends (Successful, Error, Canceled) triggers StartJobs again.
  The "upload started" mail goes out after `Run()`; found/finished/failed
  mails are sent from here too (A7).
- Jobs persisted in a started state (Paused, Broke, QuotaReached) count as
  started after a restart but nothing runs them, so with one slot they block
  the queue until the user acts (reading; see section 2).
- Overall progress = average of started jobs' progress (taskbar, A5).
- Speed and remaining time are computed only when the UI timer of C2 calls
  `RefreshDurationAndSpeed` (every 500 ms; JobControl.cs:415): a rolling
  window of the last 32 samples (ThrottledUploadStep.cs:72-126). The core
  depends on the UI for this; the new core computes it itself.

### 1.5 Per-step retry (constants in section 3)

RetryingUploadStep.Run (Steps/RetryingUploadStep.cs:27-81):
- up to 10 attempts; after a failed attempt wait 90 s (step state Broke,
  then Running again); an exception also waits 90 s;
- a quota failure waits for the quota time instead (QuotaReached) and also
  counts as an attempt;
- the attempt counter is reset when `Status.Progress` grew since the last
  attempt. In practice this never happens for video and thumbnail uploads:
  progress is read from the step's file stream, which is set to null after
  every attempt, so it reads 0 after a failure (UploadStatus.Progress getter,
  ThrottledUploadStep.cs:54-59) (reading). So a video gets at most 10
  attempts per run, about 15 minutes of retrying. ADD 5 asks for the reset
  "as in the old app"; the intended behavior (reset on real progress) only
  works in the new app if progress is measured as confirmed bytes. See
  docs/SPEC-CHANGES.md SC3;
- after 10 failures the step and job become Error; cancellation (pause,
  cancel) ends the loop without a state change.

### 1.6 Throttling (bandwidth limit)

- ThrottledReadStream (Steps/ThrottledReadStream.cs) wraps the file stream of
  video and thumbnail uploads. Static settings: `ShouldThrottle` (checkbox)
  and `GlobalLimit` in bytes per second (default 1,000,000).
- Each stream has its own counters, so the limit applies per stream, i.e.
  per running upload ("pro Job"). With one upload at a time it acts as a
  global limit.
- Algorithm: allowed bytes = elapsed ms x limit / 1000; when ahead, delay
  the read; otherwise return at most the allowed bytes (minimum 1000).
  Changing the limit or switching it on resets the counters of all streams.
- Units: the UI value is multiplied by 1000^(unit index + 1) (kByte/s =
  x1000, MByte/s = x1,000,000, ...) and stored in the property named
  `UploadLimitKByte`, which really holds bytes per second (MainForm.cs:1159-1164,
  YoutubeUploader.cs:119). Decimal units. The new port takes bytes per
  second as a plain number (ADD 5 says KB/s; A9 picks the unit, the value
  passed should be unambiguous).
- The limit is not saved; it resets at start (A1 P9).

### 1.7 Editing after (or before) the upload

JobUploader subscribes to the video's property changes (JobUploader.cs:24-48,
VideoPropertyChanged):
- thumbnail path changed: queue ThumbnailUploadStep, run;
- title, description, category, language, embeddable, license, privacy,
  public stats, publishAt changed: queue ChangeVideoDetailsStep, run;
- AddToPlaylist or PlaylistId changed: queue AddToPlaylistStep, run;
- playlist-service settings, publishAt or privacy changed: queue
  SendToPlaylistServiceStep, run;
- tags are not watched (TODO :36); notify/auto levels/stabilize cannot be
  changed after insert.
- A step is only queued if the same step type is not already waiting.

Consequences (reading):
- Edits during the upload run after the pipeline (the steps are queued
  behind it), matching the design PDF ("applied AFTER the upload").
- Edits after success run the steps; the job goes Running then Successful
  again, and the completion actions (move file, cleanup script) fire a
  second time.
- Edits of a job that has NOT started yet also queue and run the single
  step: the job starts with only that step (for example a details update
  for a video without id) and can end Successful without uploading the
  video. Likely bug; the new pipeline must apply edits of unstarted jobs to
  the job data only.
- A changed playlist adds the video to the new playlist without removing
  it from the old one (03 section 3.1).

## 2. Resume

### 2.1 What is stored, where, when

- In memory: `UploadStatus.UploadAddress` (the resumable session URI from the
  `Location` header) and `UploadStatus.LastByte` (last byte the server
  confirmed, or -1 for "from the start").
- On disk: both are plain JSON properties of the job's UploadStatus in
  ./settings/queue.json (archive.json for archived jobs). QuotaReached and
  WaitTime are not saved. The job's State is saved too.
- The job JSON also contains the whole Account object, including the access
  list with access and refresh tokens (YoutubeJob.Account has no JsonIgnore),
  so queue.json and archive.json hold token copies (reading). On load the
  app swaps in the account from accounts.json by id (MainForm.cs:678-687).
- When saved: queue.json is written only when the main window closes
  normally (MainForm.cs:573). Nothing is saved while uploading, after a job
  is added, or after a job finished. A crash, kill or power loss loses every
  queue change since the last normal close, including the session address
  of the running upload and newly found videos (reading).
- LastByte is not updated while bytes are sent; it is set only by the status
  query at the start of each attempt.

So: the session address survives a normal close and restart, but not a
crash. The spec requires persisting the resume state after each confirmed
chunk (spec/05): deliberate improvement.

### 2.2 Restart and resume rules

VideoUploadStep.Run (Steps/VideoUploadStep.cs:33-83):
1. If there is no session address, start a session (Y6) and store it.
2. Ask the server for the status (Y8, `Content-Range: bytes */<size>`):
   - 308 with `Range: bytes=0-<n>`: continue from byte n+1 (LastByte = n);
   - 308 without Range: start from byte 0 (LastByte = -1);
   - 404: session expired ("paused for too long"): restart;
   - other error status: restart;
   - unparsable answer: start from byte 0 on the same session;
   - quota error: stop, quota wait.
3. "Restart" = forget the address, start a new session, ask again, send the
   whole file.
4. Send the remaining bytes in ONE request (no chunks) from LastByte + 1.
5. On success read the video id, clear the session address.

Triggers that resume: retry after a failure (same step, same address),
"Fortsetzen" after "Pausieren", "Starten" on a broken job, and the next
start of the queue after a normal close (Running jobs were reset to
NotStarted with the address kept).

Triggers that lose the session: "Abbrechen", "Zurücksetzen", queue
"Abbrechen!" (CancelAll cancels every started job), a crash (not saved),
moving the job back from the archive (Reset(true)).

### 2.3 Known problems (reading)

| # | Problem | Evidence |
|---|---|---|
| R1 | Crash loses the queue and the session (saved only on close). | MainForm.cs:573 |
| R2 | Closing the app after the video step but before the pipeline ends (thumbnail, details, playlist): the job is reset to NotStarted, the next run rebuilds the whole pipeline, the session address was already cleared, Video.Id is not checked, so the video is uploaded a SECOND time. | JobUploader.cs:60-64, VideoUploadStep.cs:73, MainForm.cs:552-569 |
| R3 | Upload finished on the server but the answer was lost: the status query gets 200/201 with the video resource instead of 308; the code treats it as an unparsable range and sends the whole file again to the same session. What the server does then is not handled; a duplicate or an error is possible. The spec requires detecting this (spec/05). | VideoUploadStep.cs:186-205 |
| R4 | No check that the file is unchanged before resuming (LF 4); a modified file would be continued from the old offset. | VideoUploadStep.cs |
| R5 | Jobs saved as Paused, Broke or QuotaReached count as running after a restart and block the single upload slot until the user acts. | YoutubeUploader.cs:337, MainForm.cs:552-569 |
| R6 | The quota wait is a Thread.Sleep and is not saved; after a restart a QuotaReached job does not wait or resume by itself (see R5). | RetryingUploadStep.cs:90-111 |
| R7 | The session URI is logged at INFO: UploadStatus.ToString is the full JSON and is logged on every status change (YoutubeJob.cs:106), the Location is logged (VideoUploadStep.cs:97), and every request URI is logged (WebService.cs). The spec forbids logging the resume handle. | as listed |
| R8 | The whole remaining file goes in one request with an infinite timeout; a stalled connection is only noticed by TCP keep-alive. The spec requires configurable chunks and explicit timeouts. | HttpWebRequestCreator.cs, ThrottledUploadStep.cs:45 |
| R9 | 404 and other status errors always restart from 0 without telling the user why (log only). The spec wants a clear status message. | VideoUploadStep.cs:163-184 |

Google's Java client does not document resuming a session URI stored by a
previous process; the .NET client has `Resume()` for that. The new adapter
therefore plans its own status query and continuation on the library's
transport (spec/05), to be confirmed in A9/E-steps.

## 3. Exact rules: quota wait and retry constants

### 3.1 Constants

| Name (proposal) | Old value | Where | Notes |
|---|---|---|---|
| maxAttemptsPerStep | 10 | RetryingUploadStep.cs:35 | quota waits count as attempts |
| retryWait | 90 s (90000 ms) | RetryingUploadStep.cs:19 (constructor default, never overridden) | fixed, no backoff; the UI text says "Warte 01:30 Minuten" (C2) |
| attempt counter reset | when progress grew since the previous attempt | :65-70 | ineffective for file uploads (1.5) |
| quotaResetHour | 09 local time | :96-103 | see 3.2 |
| quotaRandomDelay | 1..59 minutes, uniform (`Random.Next(1, 60)`) | :98, :102 | new Random per wait |
| maxSimultaneousUploads | 1 | YoutubeUploader.cs:24 | not configurable |
| defaultSpeedLimit | 1,000,000 B/s, off | ThrottledReadStream.cs:17, :36 | UI preset 1 MByte/s |
| throttle minimum read | 1000 bytes | ThrottledReadStream.cs:60, :188 | |
| copy buffer | 81,920 bytes | ThrottledUploadStep.cs:45 | |
| TCP keep-alive | 10 s idle, 1 s interval | HttpWebRequestCreator.cs | |
| request timeout | infinite (int.MaxValue) | HttpWebRequestCreator.cs | |
| token expiry tolerance | +1 minute (after expiry) | YoutubeAccountAccess.cs | 03 section 2.3 |
| speed window | last 32 samples, UI refresh every 500 ms | ThrottledUploadStep.cs:76, JobControl | |

ADD 5 requires the attempt count and the wait to be configurable constants.

### 3.2 Quota wait

Code (RetryingUploadStep.WaitForQuotaBeforeRetry, :90-111), with `now` =
local time of the PC:
- if `now.Hour > 9`: retry at tomorrow 09:00 + r minutes;
- else (hour 0 to 9): retry at today 09:00 + r minutes;
- r = random 1..59; WaitTime = retry - now; Thread.Sleep(WaitTime); then
  clear QuotaReached and continue with the next attempt.

Worked examples (local time):
- 14:20, r = 17: wait until tomorrow 09:17 (18 h 57 min).
- 03:05, r = 40: wait until today 09:40.
- 09:30, r = 10: hour is 9, not > 9, so the target is today 09:10, which is
  in the past; Thread.Sleep with a negative time throws, the exception path
  waits 90 s instead, and the next attempt probably hits the quota again
  (reading). Edge case bug for the hour 09.

Google's rule: daily quotas reset at midnight Pacific Time (YouTube Data API
"determine quota cost" page). For a PC in Germany, midnight PT is 09:00 local
time for most of the year (CET/PST and CEST/PDT both differ by 9 hours) and
08:00 during the few weeks when only one region has switched daylight saving
time; the old rule then waits one hour longer than needed. On a PC in any
other time zone the old rule is simply wrong. The new rule: next midnight in
America/Los_Angeles plus the random delay, computed with an injected clock
(ADD 5). The C2 status first shows the fixed text "Warte bis morgen (24:00:00
Stunden)", then a 500 ms timer replaces it with a countdown to the real
wait ("Warte bis morgen (h:mm:ss Stunden)", for retries "Warte mm:ss
Minuten", JobControl.cs:225-232, :398-409).

Quota detection is only `403 youtube.quota/quotaExceeded` (03 section 1.4).
Google's current docs also describe separate daily buckets for
`videos.insert` (about 100 calls per day by default) and give conflicting
unit costs for an upload (1, 100 or 1600 units on different pages); the new
app must not rely on a fixed cost (verify in A9). A quota error from the
upload bucket and one from the general bucket both reset at midnight PT.

### 3.3 Retry timing in total (reading)

- Network failure on every attempt: 10 attempts, 9 waits of 90 s between
  them plus one after the last failure (the wait happens before the counter
  check), so about 15 minutes, then Error.
- Quota on every attempt: up to 10 daily waits, then Error.
- An Error job is not retried automatically; the user restarts it with
  "Starten" (which resumes with the kept session address).
