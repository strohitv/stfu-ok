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
