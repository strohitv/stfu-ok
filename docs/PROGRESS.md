# Progress
Last session: 2026-12-17, step F5 done (tag step-F5); CI workflow change pending (see below).
PENDING: branch ci/push-and-wait (CLAUDE.md rules R4, ci.yml concurrency/timeouts) pushed, run 50056751710; merge it when green (fix if red). Then F6.
F5 core: TemplatePort template/create/update/updateScripts(EDIT_SCRIPTS)/duplicate/move/
remove/removeAll; recycle bin = removed_at (V11), order = position (V10); binned templates
act like the empty default template in selection, schedules, start times, add-videos.
F5 UI: templates.fxml (TemplateEditModel, TemplatesController, TemplatesDialogs, Files seam),
ScriptArea (RichTextFX 0.11.7, KotlinHighlighting, script-editor.css), menu "Templates...".
Tests pinning the schema version expect 11. Test factories loading main need no new mapping.
Restore/final deletion of binned templates: step F14. Global JAR list: later step (Q173).
German texts to review: templates.*, paths.* (F4), queue.speedLimit* (F3c). No manual run.
Dev client file: ~/.local/share/stfu-ok/client_secret.json via --stfu.google.client-file.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
