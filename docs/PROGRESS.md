# Progress
Last session: 2026-12-09, step C18 Updater use cases blocked [!], after C17.
Waiting for answers to Q61-Q66 in docs/QUESTIONS.md:
- Q61 version format and comparison (pre-releases?).
- Q62 accepting an update while uploads run.
- Q63 headless run modes.
- Q64 split between core and adapters (release source, downloader,
  verifier, installer ports).
- Q65 how the app knows it was just updated (release notes once).
- Q66 error handling.
Settled before: Q10, Q19, SC14 (a) (no Updater settings; replaces the
plan's "interval"). After the answers: record them, set C18 back to [ ],
then show the test list (Gate: test list).
Branch step/c18-updater holds only the question commit (merged).
Last run: mvn clean verify green: 459 unit tests (440 testkit, 19 app), 15 ITs.
