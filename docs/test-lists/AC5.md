# AC5: screen reader check by hand (DEC Q350 a)

The owner runs this list; Opus fixes every finding with a test first. WCAG 2.1.1/2.1.2 (keyboard, no trap), 2.4.3
(focus order), 3.2.1 (on focus), 3.2.2 (on input), checked with NVDA or Narrator on Windows 11 and, if a Mac is at
hand, VoiceOver. Texts are the German ones the app shows by default.

## 0 Preparation (once)
- [ ] The same Java 25 as for the Q353 test (`java -version` says 25).
- [ ] Copy the two test JARs to the Windows machine (built 2026-12-28 with AC4b):
      `stfu-app/target/stfu-ok-windows-test.jar`,
      `stfu-ok-playlistservice-control/target/stfu-ok-playlistservice-control-windows-test.jar`.
- [ ] Start each with `java --enable-native-access=ALL-UNNAMED -jar <file>` (stfu-ok first, the control program
      second, one at a time).
- [ ] A test folder with 3 small video files (any .mp4), so that lists have entries.
- [ ] Screen reader: Narrator (Strg+Win+Enter turns it on and off) or NVDA (nvaccess.org). One of them is enough;
      both is better. Note which one and its version.
- [ ] Do not touch the mouse during a window's check; the keyboard only.
- [ ] YouTube sign-in is not needed. Open the sign-in windows and cancel them. Start no upload unless you want to
      check the taskbar bar (section 4) with a test channel.
- [ ] macOS (VoiceOver, Cmd+F5): only if a Mac is at hand; tell Opus, who builds a macOS test JAR first.

## 1 What to check in every window
For each window of section 2, go through these nine points; section 2 only adds what is special.
1. Opening: the reader says the window's title, then the control that has the focus.
2. Order: Tab goes through every control in reading order (top to bottom, left to right, group by group);
   Shift+Tab goes back the same way. Nothing is skipped, nothing invisible gets the focus, the order never jumps.
3. No trap: Tab and Shift+Tab always get out of every control again (also out of text areas and tables; in a text
   area Strg+Tab may be needed, note it).
4. Name: every control is read with a name that says what it does, never only a symbol ("+", "x", "⁂", "...").
5. Role and value: the reader says the kind ("Schaltfläche", "Kontrollkästchen", "Kombinationsfeld", "Bearbeiten",
   "Liste", "Registerkarte") and the value or state (checked or not, the chosen entry, the text in the field).
6. Help: a control with a tooltip also has it read as its help (right after the name, or on NVDA+Tab).
7. On focus (3.2.1): moving the focus never starts, saves, opens or closes anything by itself.
8. On input (3.2.2): choosing an entry, checking a box or typing never starts something, opens another window or
   moves the focus, unless the control's text says it will.
9. Leaving: Enter starts the main button, Esc cancels (in a text field the first Esc only leaves the field). After a
   window closes, the reader is back in the window below, on the control that opened it.

Write a finding as: `<window>.<point or item> | reader + version | heard: "..." | expected: "..."`.
Points 1-9 that hold need no note; tick the window.

## 1a Known before the check (Opus, 2026-12-28, found while writing this list)
- K1 (4.1.2, 1.1.1): seven buttons have no spoken name, a screen reader reads only their letter, because the
  audit takes "x" and "T" for words: "x" in the queue (Warteschlange leeren), in "Videos hinzufügen", in "Pfade"
  and three times in "Templates" (all templates, start times, planned videos); "T" in "Videos hinzufügen"
  (Template einspielen). Fixed 2026-12-28 (the audit counts a single letter as no name; the seven buttons are
  named "Warteschlange leeren", "Alle Videos entfernen", "Template einspielen", "Alle Pfade löschen", "Alle
  Templates in den Papierkorb", "Alle Startzeiten löschen", "Alle geplanten Videos löschen"); check that they are
  read so, and listen for any other control read as a single letter.

## 1b First run by the owner (Windows 11, 2026-12-28)
- YouTube sign-in was not possible, so most of the list could not be checked; the owner runs it again after
  phase YT. Everything else that was checked held, except K2.
- K2 (4.1.2) W1 menu bar: F10 read every menu of the bar only as "Menu item", without its name; the entries
  inside the menus were read fine. Cause (JavaFX 27.0.1.1): the skin's button for a menu of the bar (MenuBarButton,
  a MenuButton with a MenuButtonSkinBase) answers the reader's question for its text with null, so Windows gets an
  empty name; W3 and W13 have the same menu bar. Fixed 2026-12-28 in AccessibleViews: each such button gets its
  menu's text as its accessible text; check that F10 reads "Datei", "Kanal", ... (W3: "Template", "Bearbeiten",
  "Ansicht"; W13: "Verbindung", "Kanäle", "Aufgaben").

## 2 The windows

### stfu-ok
- [ ] **W1 Main window**
  - [ ] F10 opens the menu bar; the arrow keys read every menu ("Datei", "Kanal", "Templates", "Uploads",
        "Hilfe / Support") and its entries, sub menus included; Esc closes it.
  - [ ] Order: tabs ("Warteschlange", "Zu überwachende Pfade", "Videos, die nicht hochgeladen werden sollen"), then
        the tab's content, then "Youtube:" and its link. Strg+Bild ab / Bild auf switch the tabs and the new tab is read.
  - [ ] Tab "Warteschlange": "AutoUploader starten", "Erweitert...", "AutoUploader stoppen", "Videos hinzufügen" (+),
        "Warteschlange leeren" (x), "Warteschlange starten", "Warteschlange stoppen" (with its menu), "Alles starten",
        "Am Ende", "Programmenden abwarten", "Programme wählen" (...), the queue, the speed limit.
  - [ ] Add the 3 videos ("+"); each queue entry is read as "<title>, <state>"; the arrow keys move between them;
        "Aktionen" opens the entry's menu; Entf, F2 and Strg+Pfeil hoch/runter work and the reader says the result.
  - [ ] Point 8: "Am Ende": choosing "Herunterfahren" (or any other) starts nothing until the queue is finished.
  - [ ] Point 8, known spot: checking "Programmenden abwarten" opens "Programme wählen" at once. Note whether this
        surprised you; Opus asks you how to handle it if so.
  - [ ] Speed limit: the check box, the number and the unit are read and changing them starts nothing.
  - [ ] Tab "Zu überwachende Pfade": the login text and the list; each entry is read as its path.
  - [ ] Tab "Videos, die nicht hochgeladen werden sollen": the info text can be read, the table reads its column
        titles and cells, "Zurück", "Weiter", "Video hinzufügen", "In Warteschlange verschieben", "Aus Archiv löschen".
- [ ] **W2 Einstellungen** ("Datei > Einstellungen...")
  - [ ] Each group title ("Ordnerüberwachung", "Templates", "Aktion am Ende", "Updates", "Playlistservice",
        "Oberfläche") is read, and every field with its label (spinners with their value).
  - [ ] Point 8: "Sprache" and "Darstellung" change nothing until "Speichern"; after "Speichern" the colours change
        and the reader stays usable.
  - [ ] "Zugangsschlüssel" is read as a password field without its content; "Vergessen", "Verbindung testen".
- [ ] **W3 Templates** ("Templates > Templates...")
  - [ ] Menu bar (F10): "Template", "Bearbeiten", "Ansicht" with all entries.
  - [ ] The list, "+", "↑", "↓", "-", "x", "⁂" by their names ("Neues Template", "Nach oben", ..., "Duplizieren").
  - [ ] "Name:", "Speichern", "Verwerfen", "Expertenmodus anzeigen", then the tabs; every tab's fields in order
        ("Allgemein", "Veröffentlichung", "Sonstiges", "Playlists", "Videos planen", "Benachrichtigungen").
  - [ ] "Veröffentlichung": the start times table, its buttons ("+1", "-7", ... by their names), "Wochentag:",
        "Zeit:" (hour and minute), "Hinzufügen", the date and time field.
  - [ ] Point 8: choosing another template with unsaved changes asks first; the question is read; "Nein" keeps the
        template.
  - [ ] Expert mode on: the tab "Kotlin-Scripting (Expertenmodus)" and its tabs; each script editor is read as a
        text field with its text, the lines can be read with the arrow keys; Tab gets out of it (point 3).
- [ ] **W4 Template-Papierkorb**: the text, the table, "Wiederherstellen", "Endgültig löschen", "Papierkorb leeren",
      "Schließen"; the questions before deleting are read.
- [ ] **W5 Pfade** ("Templates > Pfade..."): the hint, the list and its five buttons by name, the group "Pfad
      bearbeiten" (every field with its label, "Pfad wählen", "Zielordner wählen"), "Alle Videos als hochgeladen
      markieren", "Speichern", "Abbrechen". The folder chooser is Windows' own; only note whether the reader returns
      to "Pfad wählen" afterwards.
- [ ] **W6 Videos hinzufügen** ("+" in the queue): the list, the buttons "+", "↑", "↓", "-", "x", "T" by name,
      "Hinzufügen", "Abbrechen". "T" opens "Template einspielen": the text, the template box, "Einspielen", "Abbrechen".
- [ ] **W7 Details bearbeiten** (queue entry, "Aktionen > Details bearbeiten" or F2): tabs "Allgemeine Daten",
      "Benachrichtigungen", "Playlists"; groups "Allgemeine Einstellungen", "Weitere Einstellungen"; "Video geplant
      veröffentlichen:" and its date and time; "Übernehmen", "Abbrechen".
  - [ ] Playlists tab: "Nach Upload in Playlist einfügen:", the playlist box, the two radio buttons read with their
        group.
- [ ] **W8 AutoUploader mit Startzeiten** ("Uploads > AutoUploader mit Startzeiten..."): the general settings, each
      path's settings, "Start", "Abbrechen"; point 8: no check box starts the AutoUploader.
- [ ] **W9 Programme wählen** ("..." next to "Programmenden abwarten"): the text, the table, "Aktualisieren",
      "Bestätigen", "Abbrechen".
- [ ] **W10 Playlists** ("Kanal > Playlists..."): the text, the table, "Playlists aktualisieren!".
- [ ] **W11 Anmelden mit Google** ("Kanal > Youtube-Account" and "Datei > Mailversand"): the group text, "Folgenden
      Link öffnen:" (read-only field), "Im Browser öffnen", "Adresse aus dem Browser einfügen:", "Übernehmen",
      "Abbrechen". Cancel it.
- [ ] **W12 Tastenkürzel** (F1), **Neue Funktionen** ("Hilfe / Support"): the list of keys and the notes can be read
      line by line; "Beim nächsten Start anzeigen", "Schließen". The update window only if one appears by itself.
- [ ] **W13 Playlistservice** ("Kanal > Playlistservice..."): if not set up, the text and "Einstellungen öffnen".
      If set up: menu bar ("Verbindung", "Kanäle", "Aufgaben"), "Erneut verbinden", "Einstellungen öffnen", tabs
      "Kanäle", "Aufgaben", "Einstellungen"; the filters ("Kanal:", "Status:", "Text:", "Von:", "Bis:").
  - [ ] Point 8, check: choosing a "Kanal" or "Status" filter reloads the table; the focus must stay on the filter.
  - [ ] "Neu ..." opens the task dialog: "Kanal:", "Video (Link oder Id):", "Playlist (Auswahl, Link oder Id):",
        "Zeitpunkt:", "Sofort", date, hour, minute, "Speichern", "Abbrechen".
- [ ] **W14 Questions and messages**: "Warteschlange leeren..." asks; an error (for example "Verbindung testen"
      with a wrong address) is read in full with its button; closing the main window gives the close question
      (first time also the hint about the tray); "Beenden" from the menu.
- [ ] **W15 Tray**: Win+B reaches the tray; the stfu-ok icon is read by its name; Enter or its menu opens the window
      again.

### Control program ("STFU-OK Playlistservice")
- [ ] **C1 Main window**: "Playlistservice:" and its state, "Starten", "Stoppen", "Logverzeichnis öffnen", "Dienst"
      (its menu), "Einstellungen ...". Point 7: nothing starts on focus.
- [ ] **C2 Einstellungen**: group "Playlistservice": the two radio buttons with their group, each with its fields
      ("Ordner des Playlistservice:", "Programm des Playlistservice (JAR):", "Adresse:", "Zugangsschlüssel:"),
      "Vergessen", "Verbindung testen"; group "Desktop": the three check boxes; group "Oberfläche": "Sprache",
      "Darstellung"; "Speichern", "Abbrechen". Point 8: choosing the other radio button only enables its fields.
- [ ] **C3 Tray and closing**: as W14 and W15 for the control program.

## 3 Results
Send the findings in the format of section 1 (or "W5 ok"). Opus turns each into a failing test and a fix, then
updates docs/accessibility-guide.md and README with anything you found (AC6 came first, owner 2026-12-28).

## 4 Also on Windows (open from AC2b-AC4b, not part of AC5's points)
- [ ] Taskbar: while an upload runs, the stfu-ok taskbar button shows the progress; it is gone when the queue ends.
- [ ] "Darstellung": "Wie das System", "Hell", "Dunkel", "Hoher Kontrast" in both programs; saving switches every
      open window at once; "Wie das System" follows Windows' light or dark mode (Einstellungen > Personalisierung >
      Farben) while the app runs.
- [ ] Windows' high contrast (Linke Alt + Linke Umschalt + Druck): both programs follow it, whatever "Darstellung"
      says; turning it off goes back.
- [ ] 200 % (Einstellungen > System > Anzeige > Skalierung): no cut texts; a window that does not fit scrolls; the
      focused control is scrolled into view.
