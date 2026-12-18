# F9b End actions "Befehl ausführen" and "Skript ausführen" in the UI: test list (DEC Q207, Q114-Q121, I1-I8)

Builds on EndActionSettings and its repository (E12b, I2), the checks at
the start (I3, I4), the settings dialog (F3b) and the run controls (F9).

## Proposals
- P-a The settings dialog edits the four values: SettingsView and
  EditSettings get commandLine, closeAppWhenCommandStarts, scriptPath,
  closeAppWhenScriptStarts; SettingsService reads and stores them through
  EndActionSettingsRepository with the other settings (one "Speichern").
  No check on saving: an empty command or a missing script is refused only
  when a run starts with that end action (Q120, I3, I4).
- P-b New group "Aktion am Ende" in the settings dialog: "Befehlszeile:"
  (text field), "Programm schließen, wenn der Befehl startet", "Skript:"
  (text field and "..." with a file chooser "Skript wählen", all files),
  "Programm schließen, wenn das Skript startet".
- P-c "Am Ende:" lists all five: "Nichts tun", "Programm schließen",
  "Herunterfahren", "Befehl ausführen", "Skript ausführen"; "Programmenden
  abwarten" works with all but "Nichts tun", as the core already does.
- P-d New German texts as in P-b and P-c, reviewed by the owner in the diff.

## Core
- [x] 1 settings returns the stored end action settings with the others.
- [x] 2 saveSettings stores them; nothing is stored when a minimum is too
      low (the existing rule refuses the whole save).
- [x] 3 Empty or blank values are stored as they are (no check on saving).

## UI
- [x] 4 SettingsModel shows and saves the four values with the rest.
- [x] 5 The "..." button fills the script path from the file chooser
      (seam like VideoFiles); cancelling keeps the field.
- [x] 6 RunControlModel lists five end actions with their German names; the
      programs checkbox is enabled for the two new ones.
- [x] 7 Starting with "Befehl ausführen" without a command shows the German
      refusal (END_COMMAND_MISSING) in the warning dialog.
- [x] 8 settings.fxml group, pseudo-locale and inventory checks, wiring
      (startup IT).
- [x] 9 README section.
