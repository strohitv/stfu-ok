# Progress
Last session: 2026-12-17, step F4 done (tag step-F4; DEC Q154-Q165, test list T1-T8).
Next: F5 templates view and script editor (Gate: test list).
F4 core: WatchPathPort update/remove/removeAll/move with checks (PathRules.isAbsolute,
duplicates by case rule, own template or empty default, move target); stored order;
last detected file saved by AutoUploaderService.enqueue; minimal TemplatePort.list.
Migrations V7-V9 (both vendors); tests pinning the schema version now expect 9.
F4 UI: tab paths.fxml (PathListModel, WatchPathItem) and dialog paths-dialog.fxml
(PathEditModel, PathsDialogController, PathsDialogs, Directories seam), menu "Pfade...".
Test factories loading main must map PathsController (fakePathsController helper).
Not done: no explicit test that run directories stay until the next start (Q158);
tie test skipped (duplicates are refused). F5 must keep the empty template entry.
German texts to review: paths.* (F4), queue.speedLimit* (F3c). No manual window run.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
