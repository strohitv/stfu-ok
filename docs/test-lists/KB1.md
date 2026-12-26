# KB1 Shortcut concept: test list (owner: accepted; DEC X7, Q260 c, Q261 a, Q262 a, Q333-Q338)

KB1 writes no code: it writes docs/analysis/12-shortcuts.md, which the owner accepts before KB2. The "tests" below
are the checks the table must pass before it is shown; KB2 and KB3 turn it into code with real tests.

## Proposals
- P1 docs/analysis/12-shortcuts.md in English, with the commands under their German UI texts (as in the app). Parts:
  the rules (keys that can be used and why the others cannot, Q260 c), the keys that are the same in every window
  (Enter, Esc, Tab, arrows, Space, F10 and the common Ctrl letters, Q334, Q335), the new menu of the main window
  (Q262 a, Q338), then one table per window: command, where it is today (button, menu entry, item menu, tab), its
  shortcut, and a note where the console view differs (for example a terminal that takes the key).
- P2 Every window is covered, found in the FXML of today:
  - Main window: menu bar, the run controls, the three tabs (Warteschlange, Zu überwachende Pfade, Videos, die nicht
    hochgeladen werden sollen), the queue entry with its "Aktionen" menu, the archive.
  - Dialogs of stfu-ok: Videos hinzufügen, Template wählen, Startzeiten, Video bearbeiten (with the video details
    editor), Pfade, Templates (all tabs), Template-Papierkorb, Playlists, Einstellungen, Anmelden mit Google,
    Programmenden abwarten (processes), Update, Neue Funktionen, Playlistservice nicht eingerichtet.
  - Playlist service: its window (Kanäle, Aufgaben, Einstellungen), the task dialog, its sign-in, and the control
    program (state line, "Dienst" menu, its settings).
  - Dialogs made in code (questions, confirmations, errors): one rule, Enter for the default answer, Esc for the
    cancelling one, no own table.
- P3 Commands are buttons, menu entries, item menus, links and tab switches. Check boxes, radio buttons and fields
  get no shortcut: they are reached by the focus (Tab, arrows) and toggled with Space, which KB3 makes complete.
- P4 The menu of the main window (Q262 a, Q338 a in the owner's order): Datei (Einstellungen…, Mailversand,
  Beenden), Kanal (Youtube-Account, Kanal öffnen, Playlists…, Playlistservice…), Templates (Templates…,
  Template-Papierkorb…, Pfade…), Uploads (Videos hinzufügen, Warteschlange starten/stoppen, Nach dem aktuellen
  Upload beenden, Alles starten/stoppen, AutoUploader starten/stoppen, Erweitert…, Am Ende…, Herunterfahren
  abbrechen, Warteschlange leeren), Hilfe (Neue Funktionen, Logverzeichnis öffnen). The three tabs get entries too
  (Q337).
- P5 The control program gets the same kind of table; it has no menu bar today, so its "Dienst" menu and its
  buttons get shortcuts only (no new menu bar, that would be a feature beyond the plan).

## Checks
- [x] 1 Every command of every window of P2 is in a table: a list made from the FXML (every Button, MenuItem,
       MenuButton, SplitMenuButton, Hyperlink and Tab) and from the item menus is compared with the table, and the
       doc says how it was made.
- [x] 2 No shortcut uses a key that Q260 (c) rules out: Ctrl+I, Ctrl+M, Ctrl+H, Ctrl+[, Ctrl+Shift+letter,
       Ctrl+digit, Ctrl+Shift+C/V, Ctrl+A/C/V/X/Z/Y.
- [x] 3 Within one window (the main window with all its tabs counts as one) no key has two meanings, and a dialog's
       key does not clash with the keys that are the same everywhere (Q335).
- [x] 4 The common letters mean the same in every window that has the command (for example Speichern, Abbrechen,
       Hinzufügen/Neu, Aktualisieren, Beenden; Q335).
- [x] 5 Every command of the main window is in the new menu, and every menu entry shows its shortcut (Q262 a).
- [x] 6 Every dialog names its Enter button and its Esc button; Esc in a text field first leaves the field (Q261 a).
- [x] 7 Every list names its focused-item commands and how the item menu opens (Q336); every tabbed window names
       how its tabs are switched (Q337).
- [x] 8 The console notes: every shortcut reaches a terminal program in raw mode, and keys that common terminals
       may keep (for example F10 and F11 in GNOME Terminal, Ctrl+PageUp/PageDown in terminals with tabs) name what
       remains (menu, mouse).
- [x] 9 macOS: the table says which modifier the desktop uses there and avoids the letters macOS keeps (Q333).
- [x] 10 Today's existing keys are kept or the table says why not: Ctrl+Space for the completion in the script
       editor (a terminal sends it as NUL, so the console can still use it).
- [x] 11 README points to the table; PLAN KB1 ticked after the owner accepted the table.
