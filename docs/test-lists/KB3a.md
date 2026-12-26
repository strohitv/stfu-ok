# KB3a Shared window keys and the small dialogs: test list (owner: open; DEC Q261 a, Q340, Q341, table 12-shortcuts.md)

## Proposals
- P1 KB3 is split (PLAN): KB3a shared keys and the small dialogs, KB3b the dialogs with lists, KB3c the templates
  window with its menu bar, KB3d the playlist service windows and the control program (other modules, which need
  the key helpers in a module of their own), KB3e the overview "Tastenkürzel". AC1 then needs KB3e and KB4.
- P2 A button's shortcut is written in its FXML, like a menu accelerator:
  `<properties shortcut="Shortcut+O"/>`, several keys with a comma ("Shortcut+R, F5"). Enter and Esc stay
  JavaFX's defaultButton and cancelButton.
- P3 One helper per window, `WindowKeys.install(scene)` (stfu-adapter-ui, keys package), called by every Dialogs
  class when it builds its Stage. It:
  - fires a button on its key while the button is enabled and shown (a button on a tab that is not shown does not
    fire, Q337 a);
  - adds the keys to the button's tooltip: an own tooltip becomes "Dateien wählen (Strg+N)", a button without one
    gets "Strg+S"; the default and the cancel button name Enter and Esc too ("Enter, Strg+S", "Esc"). Key names as in
    the menu (MenuKeys, Q339 a: "Strg" in German, JavaFX's symbols on macOS);
  - installs the Esc rule (P4).
- P4 Esc (Q261 a) leaves every text field: TextField, PasswordField, TextArea, editable ComboBox and Spinner. The
  focus goes to the window, the next Esc is the cancel button. A popup (a combo box list, the completion) closes
  first, as JavaFX does. KB2's EscapeLeavesTextFields grows to these.
- P5 Enter in a single-line field is the default button (JavaFX); in a multi-line field (the description) it adds a
  line, and Strg+S is the way to confirm from there.
- P6 Missing Enter and Esc buttons are added: "Übernehmen" of "Anmelden mit Google" becomes the default button;
  "Playlistservice nicht eingerichtet": "Einstellungen öffnen" is the default button, Esc closes the window.
- P7 The questions made in code follow Q341 (MainController Beenden, RunControlController Warteschlange leeren,
  SettingsDialogs certificate, TemplateBinDialogs). The playlist service window's questions follow in KB3d.
- P8 README section "Keyboard control" and 12-shortcuts.md section 4 say how the keys are declared and shown.

## Tests
Shared (WindowKeysTest, a test view in src/test/resources):
- [ ] 1 A button with `shortcut="Shortcut+S"` fires on Strg+S (Cmd+S on macOS) while enabled; not while disabled; not
       while it is on a tab that is not shown, and again once that tab is shown.
- [ ] 2 `shortcut="Shortcut+R, F5"`: both keys fire the button.
- [ ] 3 Tooltips: an own tooltip "Dateien wählen" becomes "Dateien wählen (Strg+N)"; no tooltip becomes "Strg+S"; the
       default button "Enter, Strg+S", the cancel button "Esc"; in English "Ctrl+S"; macOS keeps JavaFX's symbols.
- [ ] 4 Esc in a TextField, a PasswordField, a TextArea, an editable ComboBox and an editable Spinner moves the focus
       out of the field without cancelling; the next Esc fires the cancel button; Esc on a check box cancels at once.
- [ ] 5 Strg+S in a TextArea fires the button with Strg+S; Enter in the TextArea adds a line and does not fire the
       default button; Enter in a TextField fires the default button.
- [ ] 6 Every shortcut written in any FXML parses, and none uses a key the table rules out (Ctrl+I/M/H/[, J, B, W,
       A, C, V, X, Z, Y, Ctrl+Shift+letter, Ctrl+digit).
- [ ] 7 Within one FXML no key has two meanings (shortcuts, plus Enter and Esc of the default and cancel buttons).

Windows (each test loads the window with its controller, installs WindowKeys and presses the keys):
- [ ] 8 Template wählen: Enter and Strg+S "Einspielen", Esc "Abbrechen".
- [ ] 9 Startzeiten: Enter and Strg+S "Start", Esc "Abbrechen".
- [ ] 10 Video bearbeiten: Strg+O "[...]" (Thumbnail wählen), Strg+PageDown / Strg+PageUp the tabs Allgemeine Daten,
        Benachrichtigungen, Playlists, Strg+S "Übernehmen" also from the description, Enter not in the description,
        Esc "Abbrechen".
- [ ] 11 Einstellungen: Strg+O "..." (Skript wählen), Strg+T "Verbindung testen", Enter and Strg+S "Speichern", Esc
        "Abbrechen"; "Vergessen" has no key.
- [ ] 12 Anmelden mit Google: Strg+O "Im Browser öffnen", Enter and Strg+S "Übernehmen", Esc "Abbrechen".
- [ ] 13 Update: Enter "Installieren", Strg+G "Erneut versuchen", Strg+O "Zur Download-Seite", Esc "Später";
        "Installation abbrechen" has no key.
- [ ] 14 Neue Funktionen: Enter and Esc "Schließen" (as today, characterization).
- [ ] 15 Playlistservice nicht eingerichtet: Enter and Strg+E "Einstellungen öffnen", Esc closes the window.
- [ ] 16 Every Dialogs class of 8-15 installs WindowKeys on its Stage (in its Dialogs test: the stage's scene fires a
        shortcut).
- [ ] 17 Questions made in code (Q341): Beenden while uploading, Warteschlange leeren, trusting a certificate,
        Template endgültig löschen, Papierkorb leeren have the answer Q341 chooses as default button and as Esc.

Done:
- [ ] 18 Full build green (mvn -o clean install), architecture tests green, README and 12-shortcuts.md updated, PLAN
        KB3a ticked, CI green on all jobs.
