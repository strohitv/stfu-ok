# STFU-OK: accessibility guide

STFU-OK and its control program, "STFU-OK Playlistservice", are built so that you can use them with the keyboard
only, with a screen reader, with large text and with the colours you need. This guide says how, and where the
limits are. Texts of the user interface are quoted in German, as the app shows them by default, with the English
text in brackets.

The app is built against WCAG 2.2 level AA as it applies to desktop software (EN 301 549 chapter 11). There is no
formal conformance report.

## Keyboard only

- Every command has a key or a menu entry. F1, or "Hilfe / Support > Tastenkürzel" ("Help / support > Keyboard
  shortcuts"), shows all keys of the window you are in.
- F10 opens the menu bar ("Menü öffnen", "Open the menu"); the arrow keys move through it. In the main window F10
  opens the first menu with the focus on its first entry; in the other windows F10 marks the first menu and Down
  opens it. Opened with the keys, every menu, also the next one (arrow key right) and a sub menu, puts the focus on
  an entry, and a screen reader reads it with the menu's name.
- Tab and Shift+Tab move through a window; Strg+Bild ab and Strg+Bild auf (Ctrl+Page Down, Ctrl+Page Up) switch
  its tabs. On macOS, Cmd takes the place of Strg (Ctrl).
- Enter starts a window's main button ("Speichern", "OK"); Esc cancels or closes the window. In a text field the
  first Esc only leaves the field, so a second Esc is needed to close the window.
- Keys that change a list (Entf (Delete), F2, Strg+Pfeil hoch/runter (Ctrl+Up/Down)) work while the list has the
  focus and do nothing while you type in a text field.
- The settings of both programs: the list of their sections ("Bereiche der Einstellungen", "Settings sections") has
  the focus when they open; the arrow keys show a section's page, Tab moves into it and on to "Speichern" and
  "Abbrechen", and Strg+Bild ab / Strg+Bild auf show the next / previous section from anywhere. A value that cannot be
  saved shows its section with the field focused.

## Screen readers

- On Windows, Narrator and NVDA read every window of both programs. On macOS, VoiceOver does. Linux has no screen
  reader support (see "Known limits").
- Every button, field and list entry has a spoken name. A button that only shows a symbol ("+", "↑", "⁂") says what
  it does, for example "Videos hinzufügen". A queue entry is read as its video's title and state ("Mein Video, Lade
  Video hoch: 30 %"), its thumbnail as "Vorschaubild: <title>", and a watched folder as its path.
- A control's tooltip is read as its help, and so is the count or error under a field (for example "Zeichen
  vergeben: 7 von 100" under a title).
- The close question and the one-time hint when you close the main window are normal dialogs that a screen reader
  reads.
- Upload events (video found, upload started, finished, failed) can come as desktop notifications, which Narrator
  and VoiceOver read. Turn them on per template, in its tab "Benachrichtigungen" ("Notifications"), with
  "Desktop-Benachrichtigung" ("Desktop notification").

## Seeing

- "Darstellung" ("Appearance") chooses the colours: "Wie das System" ("Like the system", the default), "Hell"
  ("Light"), "Dunkel" ("Dark") and "Hoher Kontrast" ("High contrast", black on white).
  - In STFU-OK: "Datei > Einstellungen..." ("File > Settings..."), group "Oberfläche" ("Interface").
  - In the control program: "Einstellungen ..." ("Settings ..."), group "Oberfläche" ("Interface").
  - A saved choice changes every open window at once.
  - "Wie das System" follows your system's light or dark setting while the app runs; on Linux it follows the
    colours of the desktop theme.
- When Windows' own high contrast is on, both programs follow it by themselves, whatever "Darstellung" says.
- In every choice, text has a contrast of at least 4.5:1, and field borders, check boxes and the focus ring at
  least 3:1.
- Large text: the app follows your system's display scaling, up to 200 %. A window that no longer fits the screen
  scrolls instead of cutting its texts. A control that gets the focus is scrolled into view.
- Tooltips stay while you point at them, wait a moment before they hide, and Esc closes them.
- No information is shown by colour alone: a queue entry's state is also written in it.

## Known limits

- Linux: no screen reader can read the app. The JavaFX toolkit it is built with has no bridge to Orca, the Linux
  screen reader. A console view, planned for a later version, is meant for that.
- A screen reader is not told which language a window is in. Set your reader's voice to the language of the app.
- Changes you are not focused on are not announced, for example a queue entry moving to its next step. Move to the
  queue entry or the run controls to hear their state, or turn on the desktop notifications in the template.
- Windows' high contrast is followed by itself only on Windows. On macOS and Linux, choose "Hoher Kontrast" in
  "Darstellung".
- "Wie das System" is light where the system tells the app nothing about light or dark.
- At 200 % the wide tool windows (the templates window, the playlist service window) scroll both ways.

## Reporting a problem

Report it in the project's issue tracker on GitHub. Say which system (Windows, macOS, Linux and its version), which
screen reader or magnifier and its version, which window, and what you did and expected.
