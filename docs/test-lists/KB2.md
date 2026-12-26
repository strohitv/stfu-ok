# KB2 Main window menu and shortcuts: test list (owner: accepted with "Hilfe / Support" kept, Q339 a; DEC Q260 c, Q261 a, Q262 a, Q333-Q338, table 12-shortcuts.md)

## Proposals
- P1 The final menu (Q338 a, table section 2). Texts keep the "..." of today's entries. "Verwalten" goes away;
  "Hilfe / Support" stays (owner 2026-12-26). Separators as shown by "---".
  - Datei: Einstellungen... (Strg+E; macOS Cmd+,), Mailversand ▸ (Anmelden mit Google, Abmelden), ---, Beenden (Strg+Q)
  - Kanal: Youtube-Account ▸ (Anmelden mit Google, Verbindung lösen), Kanal öffnen, ---, Playlists... (Strg+P),
    Playlistservice... (Strg+D)
  - Templates: Templates... (Strg+T), Template-Papierkorb..., Pfade... (Strg+O), ---, Zu überwachende Pfade
    anzeigen (F7)
  - Uploads: Videos hinzufügen... (Strg+N), Warteschlange leeren... (Strg+L), ---, Warteschlange starten |
    Warteschlange stoppen (Strg+U), Nach dem aktuellen Upload beenden (Strg+F), AutoUploader starten | AutoUploader
    stoppen (Strg+G), AutoUploader mit Startzeiten..., Alles starten | Alles stoppen, ---, Am Ende ▸ (Nichts tun,
    Programm schließen, Herunterfahren, Befehl ausführen, Skript ausführen), Programmenden abwarten, Programme
    wählen..., Herunterfahren abbrechen (Esc), ---, Warteschlange anzeigen (F6), Videos, die nicht hochgeladen werden
    sollen, anzeigen (F8)
  - Hilfe / Support: Neue Funktionen, Logverzeichnis öffnen
- P2 A start/stop pair is ONE entry whose text follows the state, as the buttons show one at a time (Q257): Strg+U
  starts a queue that can start and stops one that can stop; Strg+G the same for the AutoUploader; "Alles" shows
  the button's text. (One key cannot sit on two entries in JavaFX.)
- P3 An entry is enabled exactly when its button or field is (a channel, the run state). "Herunterfahren abbrechen"
  stays in the menu and is enabled only while the countdown runs. A shortcut of a disabled entry does nothing.
- P4 Wiring without new Spring beans: main.fxml reaches the run controls through the included controllers
  (fx:include with fx:id, main -> queue -> run-control). RunControlController gets one function per command; its
  buttons and the menu entries call the same function, so both open the same dialogs and ask the same question
  before clearing the queue.
- P5 The shortcuts are the menu entries' accelerators, so JavaFX shows them in the menu (Q262 a). "Strg" in the
  table is JavaFX's Shortcut key (Cmd on macOS, Q333 a). On macOS Einstellungen is Cmd+, ; the operating system
  comes from os.name, given to the controller (tests set it).
- P6 How a shortcut is written in the menu (Q339 a): German key names from the ResourceBundle on Windows and Linux
  ("Strg+E", "Entf", "Bild ab"; English names in the English UI), the symbols on macOS as JavaFX shows them.
- P7 Queue list (Q336 a): Enter on the focused entry opens its "Aktionen" menu; F2 Details bearbeiten, Del Aus der
  Liste entfernen (no question, as the menu entry today), Strg+Up / Strg+Down Nach oben / Nach unten schieben
  (Cmd+Up/Down on macOS). A key does nothing when the entry does not offer the action right now.
- P8 Archive table: Del is "Aus Archiv löschen" for the selected videos (no question, as the button today).
- P9 Tabs (Q337 a): F6, F7, F8 and their entries show the tab; Strg+PageDown / Strg+PageUp show the next / previous
  tab, also while the focus is in the queue list or the archive table.
- P10 Esc (Q261 a): in the speed limit field it leaves the field (the focus goes to the window) and does nothing
  else; the next Esc is "Herunterfahren abbrechen" if the countdown runs.
- P11 The run controls (owner review): four parts in one row: Automatischer Videoupload, Warteschlange, the "Alles"
  button, and a new group "Am Ende" with its title over the end action box, "Programmenden abwarten" and "...". The
  label "Am Ende:" before the box goes away (the title says it). The shutdown row stays below.
- P12 English texts for every new entry in messages_en.properties; 12-shortcuts.md section 2 gets the final texts;
  README section "Keyboard control" says what KB2 made work.

## Tests (stfu-adapter-ui; MainControllerTest, RunControlControllerTest, a new MainWindowKeysTest)
- [ ] 1 The menu bar has the menus and entries of P1 in this order, with today's enabling (signed-in channel, no
       mail login). Replaces theMenuBarHasTheAccountEntriesEnabledAsInTheOldApp (the old menu is gone).
- [ ] 2 Every entry calls its action (extends theMenuEntriesCallTheirActions to the new entries).
- [ ] 3 Without a channel: Templates..., Template-Papierkorb..., Pfade..., Playlists..., Videos hinzufügen...,
       Warteschlange leeren... are disabled; Playlistservice... is not; Kanal öffnen is disabled without a channel link.
- [ ] 4 Each entry of P1 has its shortcut (Shortcut+E, +Q, +P, +D, +T, +O, +N, +L, +U, +F, +G, F6, F7, F8, Esc) and
       the others have none.
- [ ] 5 Pressing each shortcut in the main window fires its entry once (a key event on the scene).
- [ ] 6 macOS (os.name "Mac OS X"): Einstellungen on Shortcut+Comma; on Windows and Linux on Shortcut+E.
- [ ] 7 The menu shows "Strg+E" for Einstellungen on Linux and Windows in German, "Ctrl+E" in English, and Del as
       "Entf" / "Del" (Q339 a); on macOS JavaFX's symbols.
- [ ] 8 A shortcut of a disabled entry does nothing (Strg+T without a channel opens no window).
- [ ] 9 F10 opens the "Datei" menu (the CI runs it on Linux, Windows and macOS).
- [ ] 10 Uploads: the queue entry says "Warteschlange starten" while stopped and "Warteschlange stoppen" while
        running, enabled like the buttons; the same for the AutoUploader entry; "Alles" shows the button's text.
- [ ] 11 Strg+U starts a stopped queue and stops a running one; Strg+G starts and stops the AutoUploader; Strg+F
        finishes after the current upload only while that is possible.
- [ ] 12 Videos hinzufügen... opens the add-videos dialog; Warteschlange leeren... asks the button's question and
        "Nein" keeps the queue, "Ja" clears it.
- [ ] 13 AutoUploader mit Startzeiten... opens the start-times dialog and starts with the chosen times, as
        "Erweitert..." did; disabled while the AutoUploader runs.
- [ ] 14 Am Ende ▸ shows the five end actions as radio entries; the chosen one follows the box, and choosing an entry
        changes the box.
- [ ] 15 Programmenden abwarten follows the check box (ticked, disabled); ticking it opens "Prozesse wählen";
        Programme wählen... is enabled only while it is ticked.
- [ ] 16 Herunterfahren abbrechen is enabled only while the countdown runs; Esc then cancels the shutdown; Esc without
        a countdown does nothing.
- [ ] 17 Esc in the speed limit field moves the focus out of it and does not cancel a running countdown; the next Esc
        cancels it.
- [ ] 18 F6, F7, F8 and their entries select Warteschlange, Zu überwachende Pfade and the archive tab.
- [ ] 19 Strg+PageDown / Strg+PageUp show the next / previous tab while the focus is in the queue list, and in the
        archive table.
- [ ] 20 Enter on the focused queue entry opens its "Aktionen" menu.
- [ ] 21 F2, Del, Strg+Up, Strg+Down on the focused entry call Details bearbeiten, Aus der Liste entfernen, Nach oben
        and Nach unten schieben; a key whose action the entry does not offer (Nach oben on the first entry) does nothing.
- [ ] 22 macOS: Cmd+Up / Cmd+Down move the entry (Shortcut+Up/Down).
- [ ] 23 Del in the archive table deletes the selected videos; with none selected it does nothing.
- [ ] 24 The run controls show the groups of P11 in this order, "Am Ende" with its title, box, check box and "...".
- [ ] 25 The English menu (UiLanguage "en") has a text for every entry (no missing key).
- [ ] 26 Done: full build green (mvn -o clean install), architecture tests green, README and 12-shortcuts.md
        updated, PLAN KB2 ticked, CI green on all jobs.
