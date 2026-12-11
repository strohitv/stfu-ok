# Progress
Last session: 2026-12-11, step E4b YouTube video details done, merged,
tagged step-E4b. Next: E5 YouTube resume (Gate: test list).
E4b: DetailField enum; QueueEntry.changedDetails (all after the video step,
SC16 (a); edits add; a details success keeps only fields edited while it
ran), passed in StepRequest.changedDetails; migration V3 (table
upload_job_changed_detail), export key changedDetails.
Adapter details step: videos.list then videos.update (snippet,status) with
only the changed fields put over the read video, insert values (20, de-de,
unset publishAt removes it); missing video or no id = Rejected; errors and
retries as the insert. Thumbnail and playlist steps still Rejected (E6).
Optional RealYouTubeTest: -Preal-api, own folder, builds into
target/real-api; never run yet (needs browser, client, video): SC16 (b)
evidence still open. Last run: mvn clean verify green (unit
534+82+5+7+36+49+73+27, IT 63+7+29, none skipped). Windows/macOS CI unseen.
