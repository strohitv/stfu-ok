# Progress
Last session: 2026-12-13, step F2 done, tagged step-F2; F2b test list written, no code.
Next: F2b queue order: show docs/test-lists/F2b.md (proposals P-a..P-e), wait for OK.
Core: QueueEntryView has commands, error, retryAt (stored, migration V5);
QueuePort.entry and QueuePort.thumbnail (PNG via ThumbnailPreviewPort);
event UPLOAD_STEP_STARTED. FakeThumbnailPreview in the testkit.
UI (adapter.ui.queue): UploadItemPresenter -> UploadItemViewModel,
QueueListModel (subscribe, read pages, follow events; ports on core,
UI on FX; thumbnails 128x72, cache 200), UploadItem fx:root component,
UploadItemCell, QueueController (prototype), main.fxml TabPane.
UiBundle: bundle for components made by FXML; set from UiLanguage.
German texts written by me (M3) for review; BROKE wait does not count down.
Manual run: window with queue tab, no exception, exit 0 (empty queue).
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
