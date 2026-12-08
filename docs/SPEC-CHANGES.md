# Spec changes (legacy source vs. docs/spec)
Each entry: where the legacy source contradicts or goes beyond docs/spec,
the source location, and a proposal. The owner decides; answers go to
docs/DECISIONS.md.

- [ ] SC1 (A1) spec/02-context.md says the old app talked to Google "without
  any Google library". True for YouTube and Gmail (hand-written HTTP in
  STFU.Lib.Youtube.Services and STFU.Lib.MailSender/MailSender.cs:31), but
  the Updater uses Google.Apis.Drive.v3 1.54.0 to find and download updates
  (STFU.Lib.Updater/VersionChecker.cs:72). Proposal: no behavior change; the
  spec sentence is only imprecise. Where releases come from in the new app
  stays open for A9 (DEC QL8).

- [ ] SC2 (A4) ADD 5 "Thumbnails: load, validate and resize like the old
  ThumbnailLoader". The old app does not resize or validate thumbnails before
  upload: ThumbnailUploadStep sends the file unchanged
  (STFU.Lib.Youtube/Upload/Steps/ThumbnailUploadStep.cs:65-78). ThumbnailLoader
  (STFU.Lib.Common/ThumbnailLoader.cs) only scales images for the queue view
  and for 192x108 images in mails. Proposal: upload the file unchanged as
  before, add a validation (format, size limit) with a clear message, and use
  load/scale only for display and mail. Resizing before upload would be a new
  feature; owner decides.
- [ ] SC3 (A4) ADD 5 "the counter resets when progress is made" (as in the old
  app). In the old code the reset never fires for video and thumbnail uploads,
  because progress reads 0 after each failed attempt
  (Steps/RetryingUploadStep.cs:65-70, ThrottledUploadStep.cs:54-59,
  UploadStatus.Progress getter). Proposal: implement the intended rule, reset
  the counter when the confirmed byte count grew since the last attempt, and
  flag it as a deliberate difference.
- [ ] SC4 (A4) ADD 5 lists the steps as video, thumbnail, playlist, playlist
  service, details. The old order is video, thumbnail, details, playlist,
  playlist service (STFU.Lib.Youtube/Upload/JobUploader.cs:60-64), and the
  details step always runs once after the upload. Proposal: keep the old
  order; whether the unconditional details update stays (it costs quota) is
  an A9 question.
- [ ] SC5 (A4) ADD 5 "Editing a job's details after the upload re-runs the
  affected steps (verify)". Verified, with three legacy effects the ADD does
  not mention (docs/analysis/04-upload-pipeline-old.md 1.7): tags changes are
  not re-sent; after a successful job the completion actions (move, cleanup
  script) fire again; editing a job that has not started runs the single step
  without uploading the video. Proposal: re-send tags too, run completion
  actions once per job, and store edits of unstarted jobs without running
  steps.
