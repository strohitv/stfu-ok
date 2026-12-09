# Progress
Last session: 2026-12-09, step C10b done (tag step-C10b), after C10.
Q40 answered and recorded: moveBack of a templated archive entry queues it
without applying the template (empty details, no scripts, template id kept
as reference); a manual entry gets its template by path among its
account's directories (else the empty default) via VideoQueuing.addByPath.
Note for C12: ScriptSessions.cleanup recreates a missing session from the
entry's template, so a moved-back templated entry would run the template's
scripts at cleanup; C12 must decide whether it skips them (ask).
VideoQueuing(queue, events, evaluator, sessions, selector, watchPaths) is
used by QueueService, AutoUploaderService and ArchiveService.
Open from C9: is refusing a bandwidth limit <= 0 enough, or a minimum?
Queue persistence still in memory; no UploadPort or ScriptPort in production.
Next by plan order: C11 Publish scheduling.
Last run: mvn clean verify green: 311 unit tests (292 testkit, 19 app), 11 ITs.
