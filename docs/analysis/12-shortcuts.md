# Shortcuts of every window (step KB1, DEC Q260 c, Q261 a, Q262 a, Q333-Q338)

One list of commands for the JavaFX windows and the later console view (CLI phase). A shortcut written "Ctrl+X"
is Ctrl+X in the console everywhere and in the JavaFX windows on Windows and Linux, and Cmd+X in the JavaFX windows
on macOS (Q333). KB2 (main window) and KB3 (every other window) build it; the owner accepts this table before KB2.

"—" means: no shortcut of its own. Such a command is reached by the focus (Tab, arrows, then Enter or Space), by
the menu (F10) where it has an entry, and by the mouse. About 14 Ctrl letters are usable (below), which is not
enough for every command; rarely used and destructive commands get none.

## 1 Rules

### Usable keys
- Ctrl+D, E, F, G, K, L, N, O, P, Q, R, S, T, U. A full-screen terminal program runs in raw mode, which also frees
  Ctrl+S and Ctrl+Q (flow control) and Ctrl+C, Ctrl+Z (signals) (Q260 c).
- Not used, from Q260 (c): Ctrl+I, Ctrl+M, Ctrl+H, Ctrl+[ (a terminal sends Tab, Enter, Backspace, Esc),
  Ctrl+Shift+letter (not told apart from Ctrl+letter), Ctrl+digit (mostly not delivered), Ctrl+Shift+C/V (kept by
  many terminals), Ctrl+A, C, V, X, Z, Y (text editing in both views).
- Not used as well, found while making the table:
  - Ctrl+J: a terminal sends it as a line feed, which some terminals and serial lines also send for Enter.
  - Ctrl+B: the prefix key of tmux; a user in tmux would have to press it twice.
  - Ctrl+W: Cmd+W closes a window on macOS (Q333); Ctrl+H and Ctrl+M are out anyway (Cmd+H hides, Cmd+M
    minimizes).
- Other keys (Q334 a): Enter, Esc, Tab, Shift+Tab, the arrows, Space, Del, F1 (the overview, KB3), F2, F5, F6-F8 (main window tabs), F10,
  Ctrl+Up/Down, Ctrl+PageUp/PageDown, Ctrl+Space. A terminal delivers all of them (section 5 names the exceptions).

### The same in every window
| Key | Meaning |
|---|---|
| Enter | the default button (Speichern, Übernehmen, Hinzufügen, Bestätigen ...); in a multi-line text field and in the script editor it adds a line |
| Esc | closes a popup or the completion first, then leaves a text field (Q261 a: the focus moves to the window), then Abbrechen / Schließen |
| Tab, Shift+Tab | the next / previous field or button |
| arrows | inside a list, table, tab header, menu, radio group |
| Space | toggles a check box, presses the focused button |
| F10 | opens the menu bar (main window, Q262 a) |
| Ctrl+PageDown, Ctrl+PageUp | the next / previous tab of the tab pane that has the focus or, if none has it, of the window (Q337 a) |
| Ctrl+Space | completion in the script editor (kept as today) |

### The same letter for the same kind of command (Q335 a)
| Key | Meaning | Windows |
|---|---|---|
| Ctrl+S | Speichern / Übernehmen / confirm, also from a multi-line text field | every dialog with such a button |
| Ctrl+N | Neu / Hinzufügen to the focused list | lists with "+" or "Neu ..." |
| Del | removes the focused item (asks where the button asks today) | lists with "-", "Löschen" |
| Ctrl+L | empties the focused list (asks where the button asks today) | lists with "x", "Alle löschen", "leeren" |
| Ctrl+Up, Ctrl+Down | moves the focused item up / down | lists with "↑" "↓" |
| F2 | edits the focused item | lists with "Bearbeiten" |
| Ctrl+D | Duplizieren (templates); in the main window Playlistservice… and in the control program the "Dienst" menu | |
| Ctrl+R, F5 | Aktualisieren | windows with "Aktualisieren" |
| Ctrl+G | Erneut versuchen / Erneut verbinden ("go again") | update, playlist service window |
| Ctrl+O | Öffnen / Wählen: a file or folder chooser, the browser; in the main window Pfade… | |
| Ctrl+E | Einstellungen (macOS desktop: Cmd+,) | main window, playlist service window, control program |
| Ctrl+T | Templates / Template wählen; in the two settings windows Verbindung testen | |
| Ctrl+U | Starten / Stoppen of the main thing of the window (one key that toggles) | main window (queue), control program (service) |
| Ctrl+Q | Beenden | main window |

### Lists and focus (Q336 a)
- A list has a focused item, moved with the arrows. The list keys above act on the list that has the focus; in a
  window with one list they also work while the focus is elsewhere, except in a text field.
- Enter on a queue entry opens its "Aktionen" menu (the arrows choose, Enter runs, Esc closes it).
- A tab's own commands work only while it is shown (Q337 a). The menu commands of the main window work on every tab.

### Dialogs made in code (questions, confirmations, errors)
No table: Enter is the default answer, Esc the cancelling one, the arrows and Tab move between the answers. A
question whose default would delete or overwrite has the harmless answer as its default.

## 2 The menu of the main window (Q262 a, Q338 a)
Every entry with a shortcut shows it ("Strg+E", "Entf" from the ResourceBundle; macOS: JavaFX's symbols, Q339 a).
Commands that were only buttons got an entry (marked "new entry"). The texts are the final ones of KB2; the menu
"Hilfe / Support" keeps its name (owner 2026-12-26).

| Menu | Entry | Shortcut | Today |
|---|---|---|---|
| Datei | Einstellungen... | Ctrl+E (macOS: Cmd+,) | main.fxml "Einstellungen..." |
| Datei | Mailversand ▸ Anmelden mit Google / Abmelden | — | main.fxml#mailSignInItem, #mailSignOutItem |
| Datei | Beenden | Ctrl+Q | main.fxml "Beenden" |
| Kanal | Youtube-Account ▸ Anmelden mit Google / Verbindung lösen | — | main.fxml#channelSignInItem, #channelSignOutItem |
| Kanal | Kanal öffnen (new entry) | — | main.fxml#openChannelItem (as the status bar link) |
| Kanal | Playlists... | Ctrl+P | main.fxml#playlistsItem |
| Kanal | Playlistservice... | Ctrl+D | main.fxml "Playlistservice..." |
| Templates | Templates... | Ctrl+T | main.fxml#templatesItem |
| Templates | Template-Papierkorb... | — | main.fxml#templateBinItem |
| Templates | Pfade... | Ctrl+O | main.fxml#pathsItem |
| Templates | Zu überwachende Pfade anzeigen (new entry, the tab) | F7 | main.fxml "Zu überwachende Pfade" |
| Uploads | Videos hinzufügen... (new entry) | Ctrl+N | run-control.fxml#addVideosButton |
| Uploads | Warteschlange starten / Warteschlange stoppen (one new entry, its text follows the state) | Ctrl+U, toggles | run-control.fxml#startQueueButton, #stopQueueButton |
| Uploads | Nach dem aktuellen Upload beenden (new entry) | Ctrl+F | run-control.fxml#finishItem |
| Uploads | Alles starten / Alles stoppen (new entry) | — | run-control.fxml#allButton |
| Uploads | AutoUploader starten / AutoUploader stoppen (one new entry, its text follows the state) | Ctrl+G | run-control.fxml#startAutoUploaderButton, #stopAutoUploaderButton |
| Uploads | AutoUploader mit Startzeiten... (new entry; the button stays "Erweitert...") | — | run-control.fxml#advancedButton |
| Uploads | Am Ende ▸ Nichts tun / Programm schließen / Herunterfahren / Befehl ausführen / Skript ausführen (new entry, radio items) | — | run-control.fxml#endActionBox |
| Uploads | Programmenden abwarten (new entry, check item), Programme wählen... (new entry) | — | run-control.fxml#waitForProgramsBox, #programsButton |
| Uploads | Herunterfahren abbrechen (new entry, enabled while the countdown runs) | Esc | run-control.fxml#cancelShutdownButton |
| Uploads | Warteschlange leeren... (new entry, asks as today) | Ctrl+L | run-control.fxml#clearQueueButton |
| Uploads | Warteschlange anzeigen (new entry, the tab) | F6 | main.fxml "Warteschlange" |
| Uploads | Videos, die nicht hochgeladen werden sollen, anzeigen (new entry, the tab) | F8 | main.fxml "Videos, die nicht hochgeladen werden sollen" |
| Hilfe / Support | Neue Funktionen | — | main.fxml "Neue Funktionen" |
| Hilfe / Support | Logverzeichnis öffnen | — | main.fxml "Logverzeichnis öffnen" |

The run controls stay as buttons too; "Am Ende" is a group of its own beside them (KB2).

## 3 Main window: the tabs
| Command | Today | Shortcut | Console |
|---|---|---|---|
| tab Warteschlange / Zu überwachende Pfade / Videos, die nicht hochgeladen werden sollen | main.fxml Tabs | F6 / F7 / F8, Ctrl+PageDown/PageUp | |
| queue entry: Aktionen (menu) | upload-item.fxml#actions | Enter on the entry | |
| queue entry: Starten, Pausieren, Fortsetzen, Überspringen, Zurücksetzen, Abbrechen | upload-item.fxml#startItem, #pauseItem, #continueItem, #skipItem, #resetItem, #cancelItem | — (in "Aktionen") | |
| queue entry: Nach oben / Nach unten schieben | upload-item.fxml#moveUpItem, #moveDownItem | Ctrl+Up / Ctrl+Down | macOS Terminal: see 5 |
| queue entry: Details bearbeiten | upload-item.fxml#editItem | F2 | |
| queue entry: Aus der Liste entfernen | upload-item.fxml#removeItem | Del | |
| Warteschlange: the list of entries (no commands of its own) | queue.fxml | arrows | |
| Zu überwachende Pfade: the list (read only, no commands) | paths.fxml, watch-path-item.fxml | arrows | |
| archive: Zurück / Weiter (pages) | archive.fxml#previousButton, #nextButton | — | |
| archive: Video hinzufügen | archive.fxml#addButton | — (Ctrl+N is Videos hinzufügen of the queue) | |
| archive: In Warteschlange verschieben | archive.fxml#moveBackButton | — | |
| archive: Aus Archiv löschen | archive.fxml#deleteButton | Del on the focused video | |

## 4 Every other window

### Videos hinzufügen (add-videos.fxml)
| Command | Today | Shortcut |
|---|---|---|
| + (Dateien wählen) | #addButton | Ctrl+N |
| ↑ / ↓ | #upButton, #downButton | Ctrl+Up / Ctrl+Down |
| - | #removeButton | Del |
| x | #clearButton | Ctrl+L |
| T (Template wählen) | #templateButton | Ctrl+T |
| Hinzufügen | #confirmButton | Enter, Ctrl+S |
| Abbrechen | #cancelButton | Esc |

### Template wählen (select-template.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Einspielen | #applyButton | Enter, Ctrl+S |
| Abbrechen | #cancelButton | Esc |

### Startzeiten (start-times.fxml, from "AutoUploader mit Startzeiten…"; start-time-settings.fxml has only check boxes and fields)
| Command | Today | Shortcut |
|---|---|---|
| Start | #startButton | Enter, Ctrl+S |
| Abbrechen | #cancelButton | Esc |

### Video bearbeiten (edit-video.fxml with video-details-editor.fxml, playlist-target-editor.fxml, notification-settings-editor.fxml, date-time-field.fxml, speed-limit.fxml)
| Command | Today | Shortcut |
|---|---|---|
| tabs Allgemeine Daten / Benachrichtigungen / Playlists | video-details-editor.fxml Tabs | Ctrl+PageDown/PageUp |
| [...] (Thumbnail wählen) | video-details-editor.fxml#chooseThumbnail | Ctrl+O |
| Übernehmen | #applyButton | Enter (not in the description), Ctrl+S |
| Abbrechen | #cancelButton | Esc |

### Pfade (paths-dialog.fxml)
| Command | Today | Shortcut |
|---|---|---|
| + / ↑ / ↓ / - / x | #addButton, #upButton, #downButton, #removeButton, #removeAllButton | Ctrl+N, Ctrl+Up, Ctrl+Down, Del, Ctrl+L |
| Pfad wählen | "Pfad wählen" | Ctrl+O |
| Zielordner wählen | #chooseTargetButton | — |
| Alle Videos als hochgeladen markieren | "Alle Videos als hochgeladen markieren" | — |
| Speichern | "Speichern" | Enter, Ctrl+S |
| Abbrechen | "Abbrechen" | Esc |

### Templates (templates.fxml)
| Command | Today | Shortcut |
|---|---|---|
| templates list: + / ↑ / ↓ / - / x | "+" #addTemplate, #upButton, #downButton, #removeButton, "x" #removeAll | Ctrl+N, Ctrl+Up, Ctrl+Down, Del, Ctrl+L (on the focused list) |
| ⁂ (Duplizieren) | #duplicateButton | Ctrl+D |
| Speichern | "Speichern" | Ctrl+S (Enter adds a line in the many text fields) |
| Verwerfen | "Verwerfen" | — |
| close the window | the window's close button | Esc (as the close button today) |
| tabs Allgemein / Veröffentlichung / Sonstiges / Playlists / Videos planen / Benachrichtigungen / Kotlin-Scripting (Expertenmodus), inside it Systemfunktionen (read-only) / Verwendbare Variablen (read-only) / Referenzierte JARs / Upload-Vorbereitungsskript / Upload-Nachbereitungsskript | Tabs, #scriptingTab | Ctrl+PageDown/PageUp |
| Veröffentlichung, slots: ↑ / ↓ / - / x / Hinzufügen | #slotUpButton, #slotDownButton, "-" #removeSlots, "x" #clearSlots, #addSlotButton | Ctrl+Up, Ctrl+Down, Del, Ctrl+L, Ctrl+N (on the focused slot list) |
| Veröffentlichung, slots: +1 / -1 / +7 / -7 | #plusDayButton, #minusDayButton, #plusWeekButton, #minusWeekButton | — |
| Sonstiges: ... (Thumbnail wählen) | "..." #chooseThumbnail | Ctrl+O |
| Videos planen: + / - / x | #addPlanned, #removePlanned, #clearPlanned | Ctrl+N, Del, Ctrl+L (on the focused list) |
| Referenzierte JARs: JAR hinzufügen... | #addJar | Ctrl+N (on the JAR list) |
| script editors | the editors of the scripting tabs | Ctrl+Space completion, Esc closes it |

Ctrl+N, Del, Ctrl+L and Ctrl+Up/Down appear several times on purpose: they act on the list that has the focus
(templates, slots, planned videos, JARs), so each has one meaning (section 1, lists and focus).

### Template-Papierkorb (template-bin.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Wiederherstellen | #restoreButton | Enter |
| Endgültig löschen | #deleteButton | Del (asks as today) |
| Papierkorb leeren | #emptyButton | Ctrl+L (asks as today) |
| Schließen | #closeButton | Esc |

### Playlists (playlists.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Playlists aktualisieren! | #refreshButton | Ctrl+R, F5 |
| close | the window's close button | Esc |

### Einstellungen (settings.fxml)
| Command | Today | Shortcut |
|---|---|---|
| ... (Skript wählen) | #chooseScriptButton | Ctrl+O |
| Vergessen (Zertifikat) | #forgetCertificateButton | — |
| Verbindung testen | #testConnectionButton | Ctrl+T |
| Speichern | "Speichern" | Enter, Ctrl+S |
| Abbrechen | "Abbrechen" | Esc |

### Anmelden mit Google (sign-in.fxml) and the playlist service's sign-in (playlistservice-sign-in.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Im Browser öffnen | "Im Browser öffnen", #openBrowser | Ctrl+O |
| Übernehmen | "Übernehmen", #accept | Enter, Ctrl+S |
| Abbrechen | "Abbrechen", #cancel | Esc |

### Programmenden abwarten (processes.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Aktualisieren | #refreshButton | Ctrl+R, F5 |
| Bestätigen | #confirmButton | Enter, Ctrl+S |
| Abbrechen | #cancelButton | Esc |

### Update (update.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Installieren | #installButton | Enter |
| Erneut versuchen | #retryButton | Ctrl+G |
| Installation abbrechen | #cancelPendingButton | — |
| Zur Download-Seite | #downloadPageButton | Ctrl+O |
| Später | #laterButton | Esc |

### Neue Funktionen (release-notes.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Schließen | #closeButton | Enter, Esc |

### Playlistservice nicht eingerichtet (playlistservice-not-set-up.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Einstellungen öffnen | "Einstellungen öffnen" | Enter, Ctrl+E |

### Playlist service window (playlistservice-window.fxml; in stfu-ok and in the control program)
| Command | Today | Shortcut |
|---|---|---|
| Erneut verbinden | #reconnect | Ctrl+G |
| Einstellungen öffnen | #openSettings | Ctrl+E (the settings of the program it is shown in) |
| tabs Kanäle / Aufgaben / Einstellungen | Tabs | Ctrl+PageDown/PageUp |
| Kanäle: Kanal verknüpfen ... | #link | Ctrl+N |
| Kanäle: Verknüpfung lösen | #unlink | Del |
| Aufgaben: Aktualisieren | #refresh | Ctrl+R, F5 |
| Aufgaben: Neu ... | #newTask | Ctrl+N |
| Aufgaben: Bearbeiten ... | #editTask | F2 |
| Aufgaben: Löschen | #deleteTask | Del |
| Aufgaben: Erneut versuchen | #retryTask | Ctrl+G |
| Aufgaben: Alle löschen | #deleteAllTasks | Ctrl+L |
| Einstellungen: Speichern | #saveSettings | Ctrl+S |
| Einstellungen: Neuen Zugangsschlüssel erstellen | #renewKey | — |

Ctrl+N and Del act on the list of the tab that is shown (Kanäle or Aufgaben). Changed in KB3: "Erneut verbinden" is
always shown, so Ctrl+G is "Erneut versuchen" while the task table has the focus and "Erneut verbinden" otherwise (a
list's key comes first). The window has a menu bar (Verbindung, Kanäle, Aufgaben; DEC Q343 a).

### Aufgabe (playlistservice-task-dialog.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Speichern | #save | Enter, Ctrl+S |
| Abbrechen | #cancel | Esc |

### Control program (playlistservice-control.fxml), around the playlist service window (P5: no menu bar)
| Command | Today | Shortcut |
|---|---|---|
| Starten / Stoppen | #start, #stop | Ctrl+U, toggles |
| Logverzeichnis öffnen | #logs | — |
| Dienst (menu: einrichten, wechseln, entfernen, erneuern) | #service | Ctrl+D opens it |
| Einstellungen ... | #settings | Ctrl+E (macOS: Cmd+,) |

### Control program settings (playlistservice-control-settings.fxml)
| Command | Today | Shortcut |
|---|---|---|
| Vergessen (Zertifikat) | #forget | — |
| Verbindung testen | #test | Ctrl+T |
| Speichern | "Speichern" | Enter, Ctrl+S |
| Abbrechen | "Abbrechen" | Esc |

## 4a How the keys are written and shown (KB3)
- A button's key is in its FXML: `<properties shortcut="Shortcut+S"/>` ("Shortcut+R, F5" for two); `shortcutFor` names
  the list it acts on where several lists share keys (templates window: templates, slots, planned videos, JARs);
  `shortcutMac` gives another key on macOS (control program: Einstellungen on Cmd+,).
- Every button with a key names it in its tooltip; the default and cancel buttons also name Enter and Esc (DEC Q340 a).
- The templates window has the menus Template, Bearbeiten and Ansicht (DEC Q342 b); its list entries show no key, as
  the keys act on the focused list. In the templates window "Referenzierte JARs" is a text area, not a list.
- "Hilfe / Support > Tastenkürzel" (F1) shows the keys of every window (DEC Q344 a), read from
  stfu-adapter-ui/src/main/resources/ui/shortcuts.txt.
- The control program: Strg+U is the key of "Stoppen" while the service runs, else of "Starten".

## 5 Console notes
- Raw mode: the console view switches off the terminal's flow control and signal keys while it runs, so Ctrl+S,
  Ctrl+Q and Ctrl+U reach it; Ctrl+C is not a command (text editing, Q260 c).
- F10: GNOME Terminal opens its own menu with F10 unless that is switched off in its settings; then the mouse opens
  the console view's menu, and every entry with a shortcut works without it.
- F6-F8 and the tabs: terminals with tabs of their own (GNOME Terminal, Konsole, Windows Terminal) may keep
  Ctrl+PageUp/PageDown; then F6-F8 (main window), the mouse, or the tab header (Tab to it, then the arrows).
- Ctrl+Up/Down: macOS uses Ctrl+arrows for Mission Control by default, so in the macOS console the "Aktionen" menu
  (Nach oben / Nach unten schieben) and the mouse remain; the JavaFX windows on macOS use Cmd+Up/Down.
- Ctrl+Space reaches a terminal as NUL, so the completion works in the console too.
- F1 is delivered by every common terminal, so the overview opens in the console too.
- File and folder choosers (Ctrl+O) and the browser have no console counterpart yet; the CLI phase designs them.

## 6 How the command list was made (check 1)
Every Button, ToggleButton, MenuItem, CheckMenuItem, MenuButton, SplitMenuButton, Hyperlink and Tab of every FXML
file under src/main/resources was listed with its fx:id, its German text and its onAction, and each was found in a
table above (by fx:id, or by text where it has none). Check boxes, radio buttons, combo boxes and fields are left out
on purpose (P3): they are reached by the focus and changed with Space or the arrows. Today's only key of its own,
Ctrl+Space for the completion (CompletionPopup), is kept.
