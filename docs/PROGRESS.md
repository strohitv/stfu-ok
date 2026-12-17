# Progress
Last session: 2026-12-17, step F6 done (tag step-F6, CI run 50108792574 green on the
2nd attempt: the 1st failed on a runner glitch, disk full and inotify limit).
Next: F7 playlists and notifications views.
F6 core: TemplatePort.setNextUploadSuggestion (Q182); DirectoryStartTimes.accountId.
F6 UI: tab "Veröffentlichung" (privacy moved there, slots table, next date);
components/DateTimeField; starttimes/ StartTimesModel, StartTimeSettings (C5),
start-times.fxml, StartTimesDialogs.open(owner) { StartChoices } wired as a bean.
F9 adds the start button and passes StartChoices to startAutoUploader (Q185).
OPEN BUG (not fixed): UseCaseConfiguration.clock() is Clock.systemUTC(), but DEC Q42a
wants the system zone, so publish times and "next full hour" are computed in UTC.
Needs a fix/ branch (TDD), checking every Clock use that must stay UTC.
German texts to review: templates.slot.*, templates.weekday.*, startTimes.*, F5/F4/F3c.
Dev client file: ~/.local/share/stfu-ok/client_secret.json via --stfu.google.client-file.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen locally.
