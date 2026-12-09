# Progress
Last session: 2026-12-09, step C10 done (tag step-C10), merged into main.
Q39a-g recorded (C10 test list answers). Q40 open, not blocking: moveBack
queues without template details (proposal: go through VideoQueuing).
TemplateText (placeholders, blocks, no re-evaluation, < > stripped,
isWellFormed), ScriptConstants, Template.plannedVideoFor/malformedFields,
PlannedVideo.field. ScriptPort/ScriptSession/ScriptContext/ScriptOutcome
(FakeScriptPort; real Kotlin runtime is E1). TemplateEvaluator fills
VideoDetails, logs problems via injected System.Logger (RecordingLogger in
testkit). ScriptSessions keeps sessions per entry (cleanup for C12).
VideoQueuing is used by QueueService and AutoUploaderService
(testVideoQueuing helper in testkit). Test helper t.sh now exits non-zero.
Open from C9: is refusing a limit <= 0 enough, or a higher minimum?
Next by plan order: C11 Publish scheduling.
Last run: mvn clean verify green: 308 unit tests (289 testkit, 19 app), 11 ITs.
