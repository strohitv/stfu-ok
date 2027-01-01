# BUG6 Does a focus change reach UI Automation on Windows? Test list (DEC Q403 a, owner 2027-01-01)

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

## Proposals
- P1 Test 27 uses the window its menu click brought to the front. Under Q404 (a) that is the only one; under (b) it
  is the window that was not showing before the click.
- P2 (Q404 a) "Neue Funktionen" is one window: opening it while it shows brings it to the front with the focus on
  "Schließen". It shows the notes it has. A language switch still closes it (DEC X5).
- P3 (Q405 a) The check box in a table's tick cell (`RowNamedCheckBoxCell`, "Prozesse wählen") is named like its
  cell: the texts of its row.
- P4 The big check's smoke test keeps the Tab as a check: in every window one Tab moves JavaFX's focus, and UI
  Automation then reports a control with a name. The diagnostic output (focus log, window list) goes; a failure
  message names JavaFX's focus owner.

## Tests
1. `ReleaseNotesDialogsTest` (Q404 a): opening "Neue Funktionen" while it shows brings the same window to the front
   (no second window), focus on "Schließen".
2. `RowNamedCheckBoxCellTest` (stfu-ok-ui-keys, Q405 a): the cell's check box gives its row's text as its name; an
   empty row's check box gives none.
3. `ProcessesDialogTest` or the accessibility audit (Q405 a): in "Prozesse wählen" every row's check box has a name.
4. `MockWindowsSmokeIT` test 27 (P1): green on the Windows runner.
5. `MockWindowsSmokeIT` (P4): in each of the 11 windows, after one Tab UI Automation's focused control has a name
   (red until 3).

Kept green: every other test, with the accessibility audits. The diagnostics' removal is a refactoring (P4).
