# Progress
Last session: 2026-12-09, step C17 Manual upload use cases blocked [!],
after C16.
Waiting for answers to Q56-Q60 in docs/QUESTIONS.md:
- Q56 where drafts of the add-videos dialog live (ManualUploadPort).
- Q57 template for a file without a nearest directory.
- Q58 publish times and next-upload suggestions in the dialog.
- Q59 files already in the queue or archive.
- Q60 editing a queued video's notification settings.
Old code read: AddVideosForm.cs, TemplateVideoCreator.cs,
MainForm.cs:1172-1197. After the answers: record them in DECISIONS, set
C17 back to [ ], then show the test list (Gate: test list).
Branch step/c17-manual-upload holds only the question commit (merged).
Last run: mvn clean verify green: 439 unit tests (420 testkit, 19 app), 14 ITs.
