# Progress
Last session: 2026-12-17, step F3b done (tag step-F3b; test list accepted, DEC P1-P7).
Next: F3c speed limit controls (Gate: test list; DEC Q152).
F3b: inbound SettingsPort (settings READ, saveSettings CHANGE_CONFIGURATION) via
SettingsService; INVALID_SETTING (field, minimum seconds), nothing saved. New group
TemplateSettings(madeForKidsDefault) with TemplateSettingsRepository (app_setting
templates.madeForKidsDefault), also in the JSON export; F5 must use it for new templates.
AutoUploaderService now takes AutoUploaderSettingsRepository and reloads at each start();
markAllAsUploaded reads the stored ignore list; MissTracker reads settings lazily.
UI: settings.fxml + SettingsController/SettingsModel/SettingsDialogs (window-modal),
"Datei" > "Einstellungen..." / separator / "Beenden". Spinner minimums from SettingsModel
(controllers may not use core domain types: ArchitectureTest).
German texts to review: error.invalidSetting "{0} muss mindestens {1} s betragen." and settings.*.
Not done: no manual run of the window. Always run full mvn -o verify before code commits.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
