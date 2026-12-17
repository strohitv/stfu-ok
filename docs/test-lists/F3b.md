# F3b Settings view: test list (accepted by the owner, DEC P1-P7)

Builds on AutoUploaderSettings (DEC Q30a, Q31b, minimums 1 s / 2 s / 1 min),
its repository on app_setting (Q77, Q78), Template.madeForKids (B3) and the
F3a menu bar. DEC Q149-Q151.

## Proposals
- P-a Inbound `SettingsPort`: `settings(caller)` (READ) and
  `saveSettings(caller, EditSettings)` (CHANGE_CONFIGURATION). Plain value
  `SettingsView` / `EditSettings`: pollingInterval, safetyRescanInterval
  (null = off), stabilityPeriod (Durations), ignoredFiles (text),
  madeForKidsDefault (Boolean). The hidden values missesForPolling and
  missWindow (Q151) are not in it; saving keeps their stored values.
- P-b `INVALID_SETTING` (INVALID_INPUT), parameters: the field name
  ("pollingInterval", "safetyRescanInterval", "stabilityPeriod") and the
  minimum in whole seconds. Nothing is saved when any value is too low;
  the first failing field in the order above is reported. German text
  "{0} muss mindestens {1} Sekunden betragen."; the UI puts the German
  label of the field into {0} (MessageFormat cannot translate a string
  parameter, N6); other adapters show the field name.
- P-c The "made for kids" default is a new settings group
  `TemplateSettings(madeForKidsDefault = false)` with its own outbound port
  `TemplateSettingsRepository` (load gives the default until saved; save),
  app_setting key "templates.madeForKidsDefault" ("true"/"false"; invalid
  value = default plus warning, Q78). Like EndActionSettings (I2) it goes
  into the JSON export (SettingsData.templates). F5 uses it when a template
  is created; nothing uses it in F3b besides the port.
- P-d The AutoUploader reads the stored settings at each run start
  (AutoUploaderService gets the repository instead of a fixed value); a
  save during a run counts from the next start (like I3). "Alle Videos als
  hochgeladen markieren" reads the stored ignore list when it is called.
  The miss counters stay across runs as today.
- P-e No event on save (only one desktop caller; a web client may add one).
- P-f Dialog "Einstellungen" (settings.fxml, WINDOW_MODAL Stage owned by
  the main window like O6), opened from "Datei" > "Einstellungen..." above
  "Beenden" (separator between). Group "Ordnerüberwachung":
  "Abfrageintervall ohne Ordnerüberwachung (Sekunden)" spinner min 2,
  checkbox "Ordner regelmäßig zusätzlich durchsuchen" + spinner
  "Intervall (Minuten)" min 1 (disabled when unticked), "Wartezeit, bis
  eine Datei fertig ist (Sekunden)" spinner min 1, "Ignorierte Dateien
  (mit ; getrennt)" text field. Group "Templates": checkbox "Neue
  Templates sind standardmäßig speziell für Kinder". Buttons "Speichern" /
  "Abbrechen". Spinners are editable, whole numbers, no maximum besides the
  Int range. A stored safety rescan interval that is not whole minutes is
  shown rounded up (only possible through the database). Off keeps the
  spinner at 10 min.
- P-g `SettingsModel` per dialog: reads on open (core executor), fills the
  properties on the JavaFX thread; "Speichern" saves, closes on success,
  shows the German error in a warning dialog and stays open on failure;
  "Abbrechen" / window close saves nothing. A failed read shows the error
  instead of the dialog.

## Core: SettingsService (testkit, in-memory repositories)
- C1 settings() gives the defaults when nothing is stored
- C2 settings() gives the stored AutoUploader values and made-for-kids
  default
- C3 saveSettings stores every field and returns the new view; the
  hidden miss values stay as stored
- C4 safety rescan off (null) is stored and read back as off
- C5 each of the three durations below its minimum gives INVALID_SETTING
  with field and minimum seconds, nothing is stored (one test per field);
  exactly the minimum is accepted
- C6 saveSettings without CHANGE_CONFIGURATION gives PERMISSION_DENIED,
  settings without READ too (through PermissionEnforcement)

## Core: AutoUploader reads the stored settings (P-d)
- R1 a run started after a save polls with the new polling interval
- R2 a run started after a save uses the new stability period, ignore list
  and safety rescan interval (off: no rescan)
- R3 a save during a run does not change the running run; the next start
  uses it
- R4 markAllAsUploaded uses the ignore list stored at the call

## TemplateSettingsRepository (P-c)
- T1 contract (testkit): defaults until saved, save and load, overwrite
- T2 in-memory fake passes the contract
- T3 JDBC on SQLite passes the contract; an invalid stored value gives the
  default and a warning naming the key
- T4 JDBC on PostgreSQL passes the contract (IT)
- T5 export: SettingsData carries the templates group; the JSON writer
  writes it (key order fixed); ExportService reads it from the repository

## Wiring (stfu-app)
- W1 the SettingsPort bean is permission-protected; ProductionStartupIT
  context has it; a saved value survives a restart (DatabaseRestartIT)

## UI (stfu-adapter-ui)
- M1 SettingsModel reads on open and fills the properties (seconds,
  minutes, checkbox, text, made for kids)
- M2 save converts back to Durations (rescan off gives null) and calls
  saveSettings on the core executor; success closes
- M3 a refused save shows the German error with the field label (P-b) and
  stays open
- M4 a failed read reports the error and does not open
- M5 cancel saves nothing
- V1 main.fxml "Datei" has "Einstellungen..." and "Beenden"; the item opens
  the settings dialog
- V2 settings.fxml shows the title, groups, labels, spinners with their
  minimums, the checkboxes, the text field and the buttons; the rescan
  spinner is disabled while unticked
- V3 the pseudo-locale and I18n quality tests cover settings.fxml and the
  new keys (error.invalidSetting in every bundle that has error texts)

## Not in F3b
- The speed limit (F3c), the language selection (F13), end action
  settings and the Updater pre-release switch (later F steps), using the
  made-for-kids default when creating a template (F5).
