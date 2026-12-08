# Spec changes (legacy source vs. docs/spec)
Each entry: where the legacy source contradicts or goes beyond docs/spec,
the source location, and a proposal. The owner decides; answers go to
docs/DECISIONS.md.

- [x] SC1 (A1) spec/02-context.md says the old app talked to Google "without
  any Google library". True for YouTube and Gmail (hand-written HTTP in
  STFU.Lib.Youtube.Services and STFU.Lib.MailSender/MailSender.cs:31), but
  the Updater uses Google.Apis.Drive.v3 1.54.0 to find and download updates
  (STFU.Lib.Updater/VersionChecker.cs:72). Decision: no behavior change; the
  spec sentence is only imprecise. Where releases come from in the new app
  stays open for A9 (DEC QL8).

- [x] SC2 (A4) ADD 5 "Thumbnails: load, validate and resize like the old
  ThumbnailLoader". The old app does not resize or validate thumbnails before
  upload: ThumbnailUploadStep sends the file unchanged
  (STFU.Lib.Youtube/Upload/Steps/ThumbnailUploadStep.cs:65-78). ThumbnailLoader
  (STFU.Lib.Common/ThumbnailLoader.cs) only scales images for the queue view
  and for 192x108 images in mails. Decision: upload the file unchanged as
  before, add a validation (format, size limit) with a clear message, and use
  load/scale only for display and mail. Resizing before upload would be a new
  feature.
- [x] SC3 (A4) ADD 5 "the counter resets when progress is made" (as in the old
  app). In the old code the reset never fires for video and thumbnail uploads,
  because progress reads 0 after each failed attempt
  (Steps/RetryingUploadStep.cs:65-70, ThrottledUploadStep.cs:54-59,
  UploadStatus.Progress getter). Decision: implement the intended rule, reset
  the counter when the confirmed byte count grew since the last attempt, and
  flag it as a deliberate difference.
- [x] SC4 (A4) ADD 5 lists the steps as video, thumbnail, playlist, playlist
  service, details. The old order is video, thumbnail, details, playlist,
  playlist service (STFU.Lib.Youtube/Upload/JobUploader.cs:60-64), and the
  details step always runs once after the upload. Decision: keep the old
  order; whether the unconditional details update stays (it costs quota) is
  an A9 question.
- [x] SC5 (A4) ADD 5 "Editing a job's details after the upload re-runs the
  affected steps (verify)". Verified, with three legacy effects the ADD does
  not mention (docs/analysis/04-upload-pipeline-old.md 1.7): tags changes are
  not re-sent; after a successful job the completion actions (move, cleanup
  script) fire again; editing a job that has not started runs the single step
  without uploading the video. Decision: re-send tags too, run completion
  actions once per job, and store edits of unstarted jobs without running
  steps.

- [ ] SC6 (A5) Template selection, ADD 4 / DEC QL13 "closest matching
  directory by the old distance rule, empty default template when none
  matches". Two legacy effects (docs/analysis/05-autouploader-old.md 2.1, 2.2):
  (1) for a recursive path the distance walk stops at the drive root and still
  returns a number, so a recursive path matches files outside it
  (STFU.Lib.Youtube.Automation/Paths/Path.cs:79-98); (2) the empty default
  template has an empty title, so such an upload fails at YouTube after 10
  attempts (Internal/Templates/TemplateVideoCreator.cs:37-42). Proposal: (1)
  treat a file outside the path as "no match"; (2) options for the owner:
  (a) keep it, the entry fails with a clear error; (b) use the file name
  without extension as title when the evaluated title is empty; (c) do not
  queue the file and log it.
- [ ] SC7 (A5) Ignore rules and archive, ADD 3. (1) "ignore path" is not a
  stored per-directory flag but the per-run option "Pfad dieses mal nicht
  überwachen" of the start-times dialog (ObservationConfiguration.IgnorePath).
  (2) The "list of videos that must not be uploaded" is the archive itself.
  (3) The archive holds only successful jobs (moved at app close) and manual
  entries, not removed or failed jobs (AU MainForm.cs:552-562). (4) The
  underscore rule misses files in subdirectories for watcher events
  (AutomationUploader.cs:351 checks the relative name). Proposal: keep (1)
  to (3) as in the old app, and archive successful jobs right when they
  finish instead of at close; fix (4) by checking the file name only.
- [ ] SC8 (A5) Start-times dialog (DEC QL3 scheduling in v1). Two legacy
  effects: the global "Für alle nicht eingestellen Pfade" values are almost
  never applied because each path's start date is prefilled
  (AU Forms/ChooseStartTimesForm.cs:61-78), and "Eigener Starttag" never takes
  effect because HasCustomStartDayIndex is never set
  (AU Controls/ChooseSingleStartTimeControl.cs:130-146,
  AutomationUploader.cs:207). Proposal: implement the evident intent (global
  values for paths the user did not change; the chosen start slot is used)
  and flag it as a deliberate difference.
