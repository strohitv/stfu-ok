# Progress
Last session: 2026-12-09, step C16 Taskbar progress service blocked [!],
after C15.
Waiting for answers to Q53-Q55 in docs/QUESTIONS.md:
- Q53 overall progress formula (batch bytes, running job, or old average).
- Q54 states: error, paused, indeterminate, normal; when to clear.
- Q55 throttling rate and which updates bypass it.
Old app (read in legacy source): average of started jobs, always
"normal", 100 % when idle, never cleared (YoutubeUploader.cs:476-487,
MainForm.cs:406-458).
Branch step/c16-taskbar-progress holds only the question commit (merged).
After the answers: record them in DECISIONS, set C16 back to [ ], go on.
Last run: mvn clean verify green: 422 unit tests (403 testkit, 19 app), 13 ITs.
