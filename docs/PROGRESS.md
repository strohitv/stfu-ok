# Progress
Last session: 2026-12-09, step C9 done (tag step-C9), merged into main.
Earlier the same day: C8 (step-C8) and C6c (step-C6c, Q32 b).
Q35-Q38 answered (a) and recorded in DECISIONS.md.
BandwidthLimitPort (READ / CHANGE_CONFIGURATION), implemented by
UploadRoutine and wired protected as @Primary bean. BandwidthLimit(enabled
= false, bytesPerSecond = 1,000,000), in memory only; <= 0 refused with
INVALID_BANDWIDTH_LIMIT (my reading, not in the sources). StepRequest
.bandwidthLimit (B/s, null = none) for VIDEO and THUMBNAIL steps only;
RunningStep is now an interface with cancel() and changeBandwidthLimit(),
which the routine calls on the running throttled step (Q38).
FakeUploadPort.runningLimit shows the limit the running step uses.
Queue persistence is still in memory only; no UploadPort in production yet.
Next by plan order: C10 Template language and script use case.
Last run: mvn clean verify green: 274 unit tests (255 testkit, 19 app), 11 ITs.
