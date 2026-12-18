# Progress
Last session: 2026-12-18: steps F9b (tag step-F9b) and F10a (tag step-F10a), CI green.
Next: F10b add-videos dialog (W3, W4) and queue "+" (Gate: test list), then F10c.
F10 answers: DEC Q215-Q223 (all (a)): split F10a/b/c, core QueuePort.clear for "x",
"+"/"x" in the Warteschlange group, prepare in background, duplicate suffixes, cancel
discards without asking, thumbnail image filter.
F10a: components/VideoDetailsModel + VideoDetailsEditor (video-details-editor.fxml,
ImageFiles seam), fill(details, notifications, categories, languages, playlists,
mailLogin, newUpload), details(), notificationSettings().
F9b: settings dialog group "Aktion am Ende", five end actions (DEC V1-V4).
Owner reviews the F9 layout and texts run.*, processes.*, settings.*, videoDetails.*.
Schema version 12 (BackupBeforeMigrationTest and HeadlessStartupIT pin it).
UI tests: new FXML files and components go into ViewsInPseudoLocaleTest and
I18nQualityTest; views containing a controller need its fake in the test factories.
Main and tags step-F6..F10a not pushed. OWNER (E13a): release key, release-notes-de.html.
