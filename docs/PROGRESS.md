# Progress
Last session: 2026-12-09, step C7 done (tag step-C7), merged into main.
Q33a-j recorded (C7 test list answers; C7 not split). Q32 (overflow rescans
as misses) is open in QUESTIONS.md, not blocking; C6b behaves as option (a).
UploadPort (async: StepRequest, StepListener, StepOutcome, RunningStep) +
FakeUploadPort; FixedRandom for tests. QueueEntry: details (VideoDetails),
videoId, error (JobError), doneSteps. UploadRoutine: one slot, queue order,
file must exist, steps video/thumbnail/details/playlist/(service off),
UploadRetry 10 x 90 s, progress resets, quota = midnight Los Angeles +
1-59 min (counts as attempt, blocks only its account), auth failure ERROR.
Pause/cancel/remove free the slot (event bus subscription); stop() makes
jobs INTERRUPTED. QueuePort.editDetails reopens affected steps.
Production context lacks UploadPort (E4) besides the earlier adapters.
Next by plan order: see the first [ ] step in docs/PLAN.md.
Last run: mvn clean verify green: 251 unit tests (232 testkit, 19 app), 10 ITs.
