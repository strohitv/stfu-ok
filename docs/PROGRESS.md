# Progress
Last session: 2026-12-17: step F8 archive tab (tag step-F8), CI green on all four jobs.
Next: F9 run control views.
F8: ArchiveEntry/ArchiveEntryView.title (null for hand-added and blank titles), column
archive_entry.title (V12 both vendors), "title" in the export. Schema version is now 12
(BackupBeforeMigrationTest and HeadlessStartupIT pin it: bump both with each migration).
UI: archive/ ArchiveListModel (pages of 50, connected channel only, events read the page
again), ArchiveRows, ArchiveController (VideoFiles seam for the file chooser, showError
seam), archive.fxml as third main tab; failures of delete/move back listed in one dialog.
Earlier: F6, clock fix, F7 merged; main and tags step-F6..F8 not pushed.
UI tests: components embedded in a view are made by its controller with the view's
bundle; new FXML files go into the two inventory tests; views containing a tab need its
fake controller (fakeArchiveController, fakePathsController) in the test factories.
German texts to review: archive.*, playlistTarget.*, notificationSettings.*, playlists.*.
OWNER (E13a): release key, release-notes-de.html.
