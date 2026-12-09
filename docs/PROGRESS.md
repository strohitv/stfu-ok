# Progress
Last session: 2026-12-09, step C11 done (tag step-C11), after C9b.
C11: PublishTimeCalculator (domain), PublishSchedule (clock + zone, Q42a/b),
AutoUploaderRun.startOptions/defaultStartOptions (StartOptions: uploadPrivate,
startDate, startIndex), schedules created per directory at run start,
TemplateRepository.saveNextUploadSuggestion called per queued video (Q42).
Add-videos dialog scheduling and start-times dialog UI come later (Q42f).
Note for C12: ScriptSessions.cleanup recreates a missing session from the
entry's template, so a moved-back templated entry would run the template's
scripts at cleanup; C12 must decide whether it skips them (ask).
Note: real template repository adapters must pass the new contract test.
Queue persistence still in memory; no UploadPort or ScriptPort in production.
Next by plan order: C12 Post-upload actions.
Last run: mvn clean verify green: 340 unit tests (321 testkit, 19 app), 11 ITs.
