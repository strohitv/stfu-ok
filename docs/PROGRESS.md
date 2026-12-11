# Progress
Last session: 2026-12-11, steps E4b and E5 done, merged, tagged step-E4b and
step-E5. Next: E5b Stable script timeout tests (planned after E5), then E6.
E5 (DEC C1-C5): GoogleUploadPort speaks the resumable protocol itself on
the library transport (MediaHttpUploader cannot resume a stored session).
Handle = session address, reported at session start (0 bytes, stored but
not announced) and per chunk; only https *.googleapis.com upload addresses
are called. Resume: status query, then the rest; 200/201 = finished
(Succeeded), 404/410/other 4xx/bad Range = SessionExpired, quota/401/5xx as
before; 404/410 on a chunk = SessionExpired; Retry-After up to 32 s.
Contract: a cancelled step resumes with its handle. RealYouTubeTest got a
resume case; never run (SC16 (b) evidence still open).
Flaky: KotlinScriptPortTest.aTimeoutBelowOneSecondIsRaisedToOneSecond (and
once ExtraJarsTest) time out under load; reruns pass. Last run: mvn clean
verify green (unit 536+82+5+7+36+49+88+27, IT 63+7+29, none skipped).
