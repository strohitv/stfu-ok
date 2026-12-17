# Progress
Last session: 2026-12-18: step F9 run controls (tag step-F9), CI green on all four jobs.
Next: F9b end actions "Befehl ausführen"/"Skript ausführen" in the UI (Q207), then F10.
F9 core: RunState.WATCHING, StartAutoUploader.startQueue, stopAutoUploader, stopQueue,
changeEndAction (DEC U1-U6). UI: run/ RunControlModel + RunControlController
(run-control.fxml above the queue list: AutoUploader start/Erweitert.../stop, queue
start/stop with "Nach dem aktuellen Upload beenden", "Alles starten/stoppen", Am Ende,
Programmenden abwarten, shutdown row), ProcessesModel/ProcessesDialogs (processes.fxml).
Owner reviews the layout (design by Opus, DEC U1-U6); German texts run.*, processes.*.
Schema version 12 (BackupBeforeMigrationTest and HeadlessStartupIT pin it).
UI tests: views containing a controller need its fake (fakeRunControlController,
fakeArchiveController, fakePathsController) in the test factories; new FXML files go
into ViewsInPseudoLocaleTest and I18nQualityTest.
Main and tags step-F6..F9 not pushed. OWNER (E13a): release key, release-notes-de.html.
