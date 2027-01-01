# BUG6 Does a focus change reach UI Automation on Windows? Test list (DEC Q403 a, owner 2027-01-01; OK 2027-01-01)

## What the diagnostics showed (CI run 53162122571, Windows runner)
Test-only output in `MockWindowsSmokeIT` (commit "log javafx's window focus beside ui automation") printed JavaFX's
focus next to UI Automation's, and pressed Tab once in every window of the big check:
- **A focus change does reach UI Automation.** In all 11 windows, the control JavaFX moved the focus to by Tab is
  the one UI Automation reports, by its name. There is no gap between JavaFX and UI Automation.
- **Test 27 failed because of two "Neue Funktionen" windows.** The mock shows the notes at start, and the Help menu
  opened a second window with the same title. The test took the first window it found: the older one behind. It
  pressed Shift+Tab there, while UI Automation (right) reported the new window in front, still on "Schließen". The
  earlier findings (the window "never focused", a click that did not help) were this mix-up too. The one green run
  found the windows in the other order. So test 27 is a test bug; the second window is Q404.
- **New gap:** in "Prozesse wählen" Tab from the table lands on a row's check box, which UI Automation gets without
  a name (Q405).

## Proposals (after DEC "Answers to the BUG6 questions")
- P1 The big check's smoke tests first close the "Neue Funktionen" window that the mock shows at start (a user
  must too, since it blocks the main window), then open each window from its menu entry. Test 27 then has the only
  notes window.
- P2 (Q404) Every window opened from the main window is modal over it (JavaFX WINDOW_MODAL, owner the main window),
  as the old app's ShowDialog (`MainForm.cs` 765, 771, 837, 898, 910, 977, 1174, 1314). Eleven are so already
  (settings, paths, templates, template bin, add videos, select template, edit video, start times, processes,
  playlists, sign-in). New:
  - "Neue Funktionen", from the Help menu and at start;
  - "Update verfügbar", at start;
  - "Tastenkürzel" (the old app has none; the answer names every sub window).
  "Playlistservice" stays a window of its own (the playlist service program's window, Q272 a): not modal, no owner.
  At start the notes and the offer get the main window as owner: the start steps run once the main window shows
  (today they run while it is being built, with no window, so nothing owns them). A window opened from a sub window
  (the settings from "Playlistservice nicht eingerichtet") stays modal over that sub window, as today.
- P3 (Q405 a) The check box in a table's tick cell (`RowNamedCheckBoxCell`, "Prozesse wählen") is named like its
  cell: the texts of its row.
- P4 The smoke test keeps the Tab as a check: in every window one Tab moves JavaFX's focus, and UI Automation then
  reports a control with a name. The diagnostic output (focus log, window list) goes; a failure message names
  JavaFX's focus owner.

## Tests
1. `ReleaseNotesDialogsTest` (P2): "Neue Funktionen" on demand is WINDOW_MODAL over its owner.
2. `UpdateDialogsTest` (P2): "Update verfügbar" is WINDOW_MODAL over the owner given to the start.
3. `MainControllerTest` (P2): the start steps run once, with the main window, when it shows (not while the view
   loads, and not again after a language switch).
4. `HeadlessStartupIT` (P2): at start "Neue Funktionen" is owned by the main window and WINDOW_MODAL.
5. `ShortcutsDialogsTest` (P2): "Tastenkürzel" is WINDOW_MODAL over its owner.
6. `RowNamedCheckBoxCellTest` (stfu-ok-ui-keys, P3): the cell's check box gives its row's text as its name; an
   empty row's check box gives none.
7. `ProcessesDialogsTest` (P3): in "Prozesse wählen" every row's check box has a name.
8. `MockWindowsSmokeIT` test 27 (P1): green on the Windows runner.
9. `MockWindowsSmokeIT` (P4): in each of the 11 windows, after one Tab UI Automation's focused control has a name.

Q406 (a), else (b) (the notes area is a nameless Pane in UI Automation, CI run 53182714776):
- P5 The notes area (`NotesArea`, both notes windows) answers as a read-only text area: role TEXT_AREA, not
  editable, its plain text, selection and caret. Windows names a text area by the label tied to it, so in "Neue
  Funktionen" the heading is tied to the area (labelFor) instead of naming it by accessibleText.
10. `ReleaseNotesDialogsTest` (P5): the area is labelled by the heading, whose text is "Neue Funktionen dieser
    Version:".
11. `NotesAreaTest` (P5): the area's role is TEXT_AREA, it is not editable, and it gives its text, selection and
    caret.
12. `MockWindowsSmokeIT` test 9 green on the runner; if not, (b): the Tab check leaves out the notes area.
    Result: green in CI run 53186083220 (every job); (b) was not needed.

Dropped: the earlier test "opening the notes while they show brings the same window to the front". With the window
modal, the menu cannot be reached while it shows.

Kept green: every other test, with the accessibility audits. The diagnostics' removal is a refactoring (P4).
