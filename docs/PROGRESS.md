# Progress
Last session: 2026-12-10, step E4a YouTube video upload done, merged,
tagged step-E4a. E4 was split (DEC B1); next: E4b YouTube video details.
E4a: "made for kids" (DEC B3) and the insert options on template, video
details, migration V2, export; StepOutcome.Rejected (no retry, DEC B4).
Adapter GoogleUploadPort: resumable insert with every old field, old
defaults, Slug, type table, chunks (stfu.youtube.chunk-size, 10 MB),
progress per chunk, bandwidth limit with live change, cancel, retries in a
request (1-32 s, 2 min), quota/upload limit/401/4xx/5xx mapping, results
on the core executor; UploadPortContract (fake and adapter). App:
coreExecutor bean, youTubeUploadPort bean (fake is @Primary in app tests).
Open: real-API test and SC16 evidence (E4b); routine not started in prod.
Last run: mvn clean verify green (unit 529+82+5+7+36+49+66+27,
IT 63+7+29, none skipped). Windows/macOS CI result still to be seen.
