# Progress
Last session: 2026-12-08, C4 blocked [!] on Q25-Q27 (no code, branch removed).
Before that: C3b done (tag step-C3b). Answer Q25-Q27, then C4 can start.
Archive: ArchiveEntry (account, path, optional template, archivedAt, no
version, Q24e); ArchiveRepository + in-memory fake + contract test.
ArchiveService.archiveSuccessful (internal, for C7; SUCCESSFUL only, SC7).
ArchivePort: list (account, paged 1..500), add by hand (given account, no
template, skips archived paths, Q24a/b), delete, move back (new NOT_STARTED
entry for the own account, or the already queued one). Events
ARCHIVE_ENTRY_ADDED/_REMOVED plus queue events. Archive port wired in app.
QueueEntry.templateId is optional now (Q24c: none = empty default template).
Shared helpers in core.application UseCaseSupport.kt (failure, page check,
queue view and events). C5 got the W8 "mark all as uploaded" item (Q24f).
Open: none. Repository removes have no version check of their own.
Last run: mvn clean verify green: 116 unit tests (97 testkit, 19 app), 8 ITs.
