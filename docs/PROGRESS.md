# Progress
Last session: 2026-12-17, step F6 blocked [!] on Q181-Q188 (docs/QUESTIONS.md on
branch step/f6-scheduling-views, not merged). Last done step: F5 (tag step-F5).
Next: owner answers Q181-Q188; then record them in DECISIONS.md on the F6 branch,
update PLAN.md (split F6a/F6b and gates per Q181) and continue there.
Found for F6: core is ready (TemplatePort.update has shouldPublishAt and publish
times; RunControlPort.startTimes and startAutoUploader with ignoredThisTime,
startOptions, defaultStartOptions). Missing: a port operation for the next upload
suggestion (Q182), a date-time input (Q184), the start control (F9, Q185).
F5 put "Sichtbarkeit" in "Sonstiges" (Q183).
CI rule R4: push the branch, wait for CI, fix, merge when green (CLAUDE.md).
German texts to review: templates.*, paths.* (F4), queue.speedLimit* (F3c).
Dev client file: ~/.local/share/stfu-ok/client_secret.json via --stfu.google.client-file.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
