# KB3 Keyboard control of every other window: test list (DEC Q261 a, Q340, Q341 a, table 12-shortcuts.md)

One step (owner 2026-12-26). All parts accepted by the owner: A (shared keys, the small dialogs, the questions), B
(dialogs with lists), C (templates window with its menu bar), D (playlist service windows and control program), E
(the overview "Tastenkürzel"); Q341 a, Q342 b, Q343 a, Q344 a.

## Part A

### Proposals
- P1 (not taken: the owner keeps KB3 as one step.)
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
- P7 The questions made in code follow Q341 a: "Nein" on Enter and Esc (MainController Beenden, RunControlController Warteschlange leeren,
  SettingsDialogs certificate, TemplateBinDialogs). The playlist service window's questions follow in part D.
- P8 README section "Keyboard control" and 12-shortcuts.md section 4 say how the keys are declared and shown.

### Tests
Shared (WindowKeysTest, a test view in src/test/resources):
- [x] 1 A button with `shortcut="Shortcut+S"` fires on Strg+S (Cmd+S on macOS) while enabled; not while disabled; not
       while it is on a tab that is not shown, and again once that tab is shown.
- [x] 2 `shortcut="Shortcut+R, F5"`: both keys fire the button.
- [x] 3 Tooltips: an own tooltip "Dateien wählen" becomes "Dateien wählen (Strg+N)"; no tooltip becomes "Strg+S"; the
       default button "Enter, Strg+S", the cancel button "Esc"; in English "Ctrl+S"; macOS keeps JavaFX's symbols.
- [x] 4 Esc in a TextField, a PasswordField, a TextArea, an editable ComboBox and an editable Spinner moves the focus
       out of the field without cancelling; the next Esc fires the cancel button; Esc on a check box cancels at once.
- [x] 5 Strg+S in a TextArea fires the button with Strg+S; Enter in the TextArea adds a line and does not fire the
       default button; Enter in a TextField fires the default button.
- [x] 6 Every shortcut written in any FXML parses, and none uses a key the table rules out (Ctrl+I/M/H/[, J, B, W,
       A, C, V, X, Z, Y, Ctrl+Shift+letter, Ctrl+digit).
- [x] 7 Within one FXML no key has two meanings (shortcuts, plus Enter and Esc of the default and cancel buttons).

Windows (each test loads the window with its controller, installs WindowKeys and presses the keys):
- [x] 8 Template wählen: Enter and Strg+S "Einspielen", Esc "Abbrechen".
- [x] 9 Startzeiten: Enter and Strg+S "Start", Esc "Abbrechen".
- [x] 10 Video bearbeiten: Strg+O "[...]" (Thumbnail wählen), Strg+PageDown / Strg+PageUp the tabs Allgemeine Daten,
        Benachrichtigungen, Playlists, Strg+S "Übernehmen" also from the description, Enter not in the description,
        Esc "Abbrechen".
- [x] 11 Einstellungen: Strg+O "..." (Skript wählen), Strg+T "Verbindung testen", Enter and Strg+S "Speichern", Esc
        "Abbrechen"; "Vergessen" has no key.
- [x] 12 Anmelden mit Google: Strg+O "Im Browser öffnen", Enter and Strg+S "Übernehmen", Esc "Abbrechen".
- [x] 13 Update: Enter "Installieren", Strg+G "Erneut versuchen", Strg+O "Zur Download-Seite", Esc "Später";
        "Installation abbrechen" has no key.
- [x] 14 Neue Funktionen: Enter and Esc "Schließen" (as today, characterization).
- [x] 15 Playlistservice nicht eingerichtet: Enter and Strg+E "Einstellungen öffnen", Esc closes the window.
- [x] 16 Every Dialogs class of 8-15 installs WindowKeys on its Stage (in its Dialogs test: the stage's scene fires a
        shortcut).
- [x] 17 Questions made in code (Q341 a): Beenden while uploading, Warteschlange leeren, trusting a certificate,
        Template endgültig löschen, Papierkorb leeren have "Nein" as default button and as Esc.

Done:
- [x] 18 (moved to the end of the list: test 46)

## Part B: dialogs with lists (owner: accepted)

### Proposals
- PB1 A dialog with one list gets the list keys on its buttons, in the FXML: "+" Strg+N, "↑" / "↓" Strg+Up /
  Strg+Down, "-" Del, "x" Strg+L, plus the table's other keys. They work wherever the focus is in the dialog.
- PB2 Keys that change a list (Del, Strg+L, Strg+Up, Strg+Down, F2) do nothing while a text field has the focus, so
  Del deletes text there (table: "except in a text field"). WindowKeys decides this by the key, for every window.
- PB3 A window without a cancel button closes on Esc: `WindowKeys.install(scene, texts, close = stage::hide)`
  (Playlists; "Playlistservice nicht eingerichtet" moves to it).
- PB4 Missing Enter and Esc buttons: Template-Papierkorb "Wiederherstellen" becomes the default button, Pfade
  "Abbrechen" the cancel button.

### Tests
- [x] 19 WindowKeysTest: Del and Strg+L fire their buttons while a list has the focus, not while a text field has
        it (Del deletes a letter there); Strg+N fires in both.
- [x] 20 WindowKeysTest: Esc in a window without a cancel button calls `close`; with one, the cancel button.
- [x] 21 Videos hinzufügen: Strg+N "+", Strg+Up / Strg+Down "↑" / "↓", Del "-", Strg+L "x", Strg+T "T", Enter and Strg+S
        "Hinzufügen", Esc "Abbrechen".
- [x] 22 Pfade: Strg+N, Strg+Up, Strg+Down, Del, Strg+L on its list buttons, Strg+O "Pfad wählen", Enter and Strg+S
        "Speichern", Esc "Abbrechen"; "Zielordner wählen" and "Alle Videos als hochgeladen markieren" have no key; Del
        in its path field deletes text only.
- [x] 23 Template-Papierkorb: Enter "Wiederherstellen", Del "Endgültig löschen" and Strg+L "Papierkorb leeren" (both
        ask, "Nein" on Enter), Esc "Schließen".
- [x] 24 Playlists: Strg+R and F5 "Playlists aktualisieren!", Esc closes the window.
- [x] 25 Programmenden abwarten: Strg+R and F5 "Aktualisieren", Enter and Strg+S "Bestätigen", Esc "Abbrechen".
- [x] 26 The Dialogs classes of 21-25 install WindowKeys (checked in their Dialogs tests).

## Part C: templates window (owner: accepted)

### Proposals
- PC1 The window has four lists with the same keys (templates, slots, planned videos, JARs). A button's key then
  acts only while the focus is in its list: `<properties shortcut="Shortcut+N" shortcutFor="slotTable"/>` (the
  fx:id of the list). Without a focused list of its own, the key does nothing.
- PC2 The menu bar (Q342 b): "Template" (Neues Template, Duplizieren Strg+D, Nach oben, Nach unten, Löschen, Alle
  löschen, ---, Speichern Strg+S, Verwerfen, ---, Schließen Esc), "Bearbeiten" (the slot, planned-videos and JAR list
  commands), "Ansicht" (the seven tabs). List entries show no key in the menu.
- PC3 Esc closes the window as its close button does today (with today's question about unsaved changes).
- PC4 The script editors count as text fields: Esc closes the completion first, then leaves the editor, then closes
  the window; Enter adds a line; Strg+Space stays the completion.
- PC5 "Speichern" stays the default button as today: Enter in a single-line field saves, in a multi-line field or
  the script editor it adds a line; Strg+S saves from everywhere.

### Tests
- [x] 27 WindowKeysTest: with `shortcutFor`, Strg+N fires only the button of the list that has the focus, and
        nothing when none of them has it.
- [x] 28 Templates list (focused): Strg+N "+", Strg+Up / Strg+Down "↑" / "↓", Del "-", Strg+L "x"; Strg+D "⁂"
        (Duplizieren) also elsewhere.
- [x] 29 Veröffentlichung (slot table focused): Strg+N "Hinzufügen", Strg+Up / Strg+Down, Del "-", Strg+L "x"; +1, -1,
        +7, -7 have no key.
- [x] 30 Sonstiges: Strg+O "..." (Thumbnail wählen); Videos planen (list focused): Strg+N, Del, Strg+L; Referenzierte
        JARs (list focused): Strg+N "JAR hinzufügen...".
- [x] 31 Strg+S "Speichern" from a single-line field, a multi-line field and a script editor; Enter saves only from a
        single-line field.
- [x] 32 Strg+PageDown / Strg+PageUp switch the main tabs; inside "Kotlin-Scripting" they switch its own tabs.
- [x] 33 Script editor: Esc closes the open completion, the next Esc leaves the editor, the next closes the window.
- [x] 34 Esc closes the window as its close button does (same question about unsaved changes).
- [x] 35 The menu bar of Q342: its menus and entries in order, each entry's key, and each entry calls what its button
        calls.

## Part D: playlist service windows and control program (owner: accepted)

### Proposals
- PD1 These windows are in stfu-ok-playlistservice-window and -control, which do not depend on stfu-adapter-ui. The key
  helpers (MenuKeys, WindowKeys, EscapeLeavesTextFields, Questions) move to a new small module `stfu-ui-keys`
  (JavaFX only, with its own key names bundle), used by all three. A refactoring: same tests, moved.
- PD2 The menu bar (Q343 a): "Verbindung" (Erneut verbinden Strg+G, Einstellungen öffnen Strg+E), "Kanäle", "Aufgaben";
  entries whose key acts on a tab show no key; an entry opens its tab first.
- PD3 Its questions (Verknüpfung lösen, Aufgabe löschen, Alle löschen, Neuen Zugangsschlüssel erstellen) answer "Nein"
  on Enter and Esc (Q341 a).

### Tests
- [x] 36 stfu-ui-keys holds the helpers and their tests; stfu-adapter-ui and both playlist service modules use it; the
        architecture tests allow it (JavaFX only, no core).
- [x] 37 Playlist service window: Strg+G "Erneut verbinden" (only while not connected), Strg+E "Einstellungen öffnen",
        Strg+PageDown / Strg+PageUp the tabs; Kanäle: Strg+N "Kanal verknüpfen ...", Del "Verknüpfung lösen";
        Aufgaben: Strg+R and F5 "Aktualisieren", Strg+N "Neu ...", F2 "Bearbeiten ...", Del "Löschen", Strg+G "Erneut
        versuchen", Strg+L "Alle löschen"; Einstellungen: Strg+S "Speichern"; "Neuen Zugangsschlüssel erstellen" has no
        key. A tab's keys work only while it is shown.
- [x] 38 Its four questions answer "Nein" on Enter and Esc.
- [x] 39 Aufgabe dialog: Enter and Strg+S "Speichern", Esc "Abbrechen". Its sign-in: Strg+O "Im Browser öffnen", Enter
        (default button) and Strg+S "Übernehmen", Esc "Abbrechen".
- [x] 40 Control program: Strg+U starts a stopped service and stops a running one, Strg+D opens the "Dienst" menu,
        Strg+E "Einstellungen ..." (Cmd+, on macOS); its settings: Strg+T "Verbindung testen", Enter and Strg+S
        "Speichern", Esc "Abbrechen", "Vergessen" no key.
- [x] 41 The menu bar of Q343: menus and entries in order, their keys, each calls what its button calls; it shows in
        stfu-ok and in the control program.

## Part E: the overview "Tastenkürzel" (owner: accepted)

### Proposals
- PE1 (Q344 a) A list in the resources (window, command, keys), compared with the views by a test; opened by "Hilfe /
  Support > Tastenkürzel" and F1.
- PE2 A window "Tastenkürzel": one tab per window (Hauptfenster first), each a table "Befehl | Taste", the keys
  written as in the menu (Q339 a), in the UI's language; Esc and "Schließen" close it.

### Tests
- [ ] 42 "Hilfe / Support > Tastenkürzel" (and the key of Q344) opens the overview.
- [x] 43 The overview shows every window of the table with its commands and keys; in English with "Ctrl".
- [x] 44 The overview's list and the views agree: every key written in a view is in the list for that window, and
        every key of the list exists in its view (no drift).
- [x] 45 The overview window itself: Esc and Enter "Schließen", Strg+PageDown / Strg+PageUp its tabs.

## Done
- [ ] 46 Full build green (mvn -o clean install), architecture tests green, README and 12-shortcuts.md updated (how keys
        are declared and shown, the menu bars, the overview), PLAN KB3 ticked, CI green on all jobs.

