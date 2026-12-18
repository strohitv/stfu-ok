# Progress
Last session: 2026-12-18: step F9b (tag step-F9b), CI green on all four jobs.
F10 blocked [!] with Q215-Q223 on branch step/f10-manual-upload (not pushed).
F9b: SettingsView/EditSettings.endActions (EndActionSettings), SettingsService saves
them; settings dialog group "Aktion am Ende" (ScriptFiles seam for "..."); "Am Ende:"
lists all five end actions (DEC V1-V4).
F9: RunState.WATCHING, separate AutoUploader/queue start and stop, changeEndAction,
run-control.fxml above the queue, "Prozesse wählen" (DEC U1-U6).
Owner reviews the F9 layout and the texts run.*, processes.*, settings.* (end actions).
Schema version 12 (BackupBeforeMigrationTest and HeadlessStartupIT pin it).
UI tests: views containing a controller need its fake in the test factories; new FXML
files go into ViewsInPseudoLocaleTest and I18nQualityTest.
Main and tags step-F6..F9b not pushed. OWNER (E13a): release key, release-notes-de.html.
