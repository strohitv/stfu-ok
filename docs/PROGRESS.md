# Progress
Last session: 2026-12-18: F10b, F10c, F11 merged (tags step-F10b, step-F10c, step-F11).
F12 blocked [!] with Q225-Q228 on branch step/f12-remaining-windows (not pushed); new
step F15 script editor autocompletion (owner request, DEC X1, ADD section 1).
F10b: addvideos/ AddVideosModel (drafts, editor per draft, W4 SelectTemplateDialogs).
F10c: QueuePort.clear (all removed before the events), QueueEntryView.videoUploaded,
"x" with the old question, item menu "Details bearbeiten", editvideo/ EditVideoDialogs.
F11: javafx-web (WebView NotesView, links to the browser), update/ UpdateModel +
UpdateDialogs, ReleaseNotesModel + ReleaseNotesDialogs, "Hilfe / Support" menu, settings
group "Updates"; MainController.started runs release notes then the update check.
CI glitches this session (one rerun each): inotify watcher race, Maven Central POM.
Owner reviews texts: run.*, processes.*, settings.*, videoDetails.*, addVideos.*,
selectTemplate.*, editVideo.*, update.*, releaseNotes.* (update.ask.text is new).
Schema version 12 (BackupBeforeMigrationTest and HeadlessStartupIT pin it).
Main and tags step-F6..F11 not pushed. OWNER (E13a): release key, release-notes-de.html.
