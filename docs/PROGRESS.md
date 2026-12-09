# Progress
Last session: 2026-12-09, step C12 blocked [!] on branch
step/c12-post-upload-actions: Q43-Q46 open in QUESTIONS.md (no code yet).
Step C11 done before (tag step-C11).
C11: PublishTimeCalculator (domain), PublishSchedule (clock + zone, Q42a/b),
AutoUploaderRun.startOptions/defaultStartOptions (StartOptions: uploadPrivate,
startDate, startIndex), schedules created per directory at run start,
TemplateRepository.saveNextUploadSuggestion called per queued video (Q42).
Add-videos dialog scheduling and start-times dialog UI come later (Q42f).
Found in C12: UploadRoutine.complete archives at once, which removes the
entry and closes its script session before any cleanup could run (Q45).
Note: real template repository adapters must pass the new contract test.
Queue persistence still in memory; no UploadPort or ScriptPort in production.
Next: C12 once Q43-Q46 are answered.
Last run: mvn clean verify green: 340 unit tests (321 testkit, 19 app), 11 ITs.
