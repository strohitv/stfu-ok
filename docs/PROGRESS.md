# Progress
Last session: 2026-12-09, step C15 Playlists core blocked [!], after C14.
Waiting for answers to Q50-Q52 in docs/QUESTIONS.md:
- Q50 playlist list: cache, refresh triggers (start, button, sign-in),
  failure handling.
- Q51 changing the playlist after its step ran: keep old membership?
- Q52 scope of the playlist-service placeholder (port, settings value,
  always-skipped step).
Already there from C7/C10: the PLAYLIST step (skipped without a playlist
id), re-run on change, PLAYLIST_SERVICE always skipped, the template's
playlist fields copied by the evaluator.
Branch step/c15-playlists-core holds only the question commit (merged).
After the answers: record them in DECISIONS, set C15 back to [ ], go on.
Last run: mvn clean verify green: 410 unit tests (391 testkit, 19 app), 12 ITs.
