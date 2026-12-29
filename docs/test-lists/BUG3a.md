# BUG3a Name the menus' popups: test list (DEC Q379 a, Q380 a; cause: BUG3.md)

## Proposals
- P1 One place for all three windows: `AccessibleViews.prepare` (stfu-ui-keys), which already names the bar's
  buttons (K2) and which the main window, the templates window and the control program's window all run. No change
  in the FXML or in the controllers.
- P2 What gets the name: when a menu of a prepared menu bar opens, the node with the role CONTEXT_MENU in its popup
  gets the menu's text as its accessible text (bound, so it follows the text). Found with public API only: the open
  popup windows (`Window.getWindows()`), the popup whose owner is that menu's button in the bar, the node with
  `accessibleRole == CONTEXT_MENU` in its scene.
- P3 Sub menus too (main window: "Mailversand", "Youtube-Account", the end action menu): a sub menu's popup gets the
  sub menu's text. AC5 W1 asks for the sub menus to be read.
- P4 Nothing else changes: no other popup (a context menu of a list, a combo box's list) gets a name from this; F10
  stays as DEC Q262 a says (the main window opens the first menu; the templates window and the control program keep
  JavaFX's own F10, where the bar's buttons already carry their names from K2).
- P5 The Windows test (Q380 a) is `MenuNamesWindowsIT` in stfu-adapter-ui, in the CI step that already runs real
  JavaFX windows ("desktop ui integration tests", Windows and macOS); it is skipped on every system but Windows. It
  asks Windows over UI Automation with PowerShell (`System.Windows.Automation`, part of Windows, nothing to install)
  and starts nothing outside the test. A test window with a menu bar like the main window's ("Datei" with the sub
  menu "Mailversand", "Kanal"), prepared by `AccessibleViews.prepare`.
- P6 RED on CI first (the red CI run counts as the failing test, CLAUDE.md Git): the Windows test is pushed before
  the fix and must fail there because the name is empty. If it passes without the fix, the cause of BUG3.md is wrong:
  then I stop and report, no fix is guessed.
- P7 If JavaFX's headless platform (the unit tests) cannot show a menu's popup, tests 1-5 run as real-window tests in
  the same CI step instead (Windows and macOS; Linux has no display there); I would say so before moving them.
- P8 Docs: docs/accessibility-guide.md line 15 gets what F10 reads ("Datei, Menü"); README's accessibility section
  if it describes the menu bar. The owner's check by hand is part of the big Windows check (CS7).

## Tests
Unit tests, stfu-ui-keys `AccessibleViewsTest` (headless JavaFX, a shown window with a prepared menu bar):
1. A menu of the bar that is opened (`show()`, as the main window's F10 does) names its popup's item list with its
   text: the CONTEXT_MENU node in the popup answers TEXT with "Datei".
2. The next menu opened (as the arrow key right does) names its own popup: "Kanal", not "Datei".
3. A menu opened a second time (after it was closed) is still named.
4. A sub menu opened inside a menu names its popup with the sub menu's text: "Mailversand".
5. A context menu that does not belong to a menu bar (shown on a button) keeps its item list without a name.

Integration test, stfu-adapter-ui `MenuNamesWindowsIT` (Windows only, real window, UI Automation):
6. The first menu opened as F10 opens it: the element that UI Automation reports as focused, or the nearest element
   of type Menu above it, is named "Datei". RED on CI before the fix (P6).
7. After the arrow key right (JavaFX's Robot): the same answer is "Kanal".
8. After the menu is closed with Esc: no element of type Menu named "Datei" or "Kanal" is left open.

## Result of P6 (2026-12-29): the cause of BUG3.md is not shown; BUG3a is stopped
- Throw-away branch `spike/BUG3a-red-on-windows` (never merged): the Windows test alone, before any fix, CI run
  52583804443, Windows job, step "desktop ui integration tests".
- Tests 6 and 7 passed without the fix. UI Automation's focused element after the first menu opened (as F10 opens it)
  was `'Datei' (ControlType.MenuItem)`, after the arrow key right `'Kanal' (ControlType.MenuItem)`: the bar's buttons,
  named by K2. So the K2 fix reaches Windows, and the focused element is not what is unnamed.
- Test 8 failed in its first check: no element of type Menu was found in the test process's windows while the menu
  was open (`while open: []`). The popup's item list (unnamed in JavaFX, unit test 1) was not found in the window tree
  that way.
- The owner's test JAR (stfu-app/target/stfu-ok-windows-test.jar, 2026-12-29 13:39) holds the K2 fix
  (AccessibleViews.nameMenuButtons in its stfu-ui-keys).
- Unit test 1 (headless) is red as expected (the popup's CONTEXT_MENU node answers TEXT with null); kept on the
  throw-away branch. The headless platform can show the popup (P7 not needed).
- What is still unknown: what Narrator speaks "Menu" for. Narrator also reacts to events (focus changed, menu
  opened), not only to the focused element; the unnamed popup is a likely candidate, but that is not shown. Q381.
- Second run in English (owner 2026-12-29: "maybe that's it"), CI run 52591308684, all jobs green: the runner's
  Windows is English (culture and UI culture en-US). With English menus ("File", "Channel", JVM en_US) and with
  German ones (JVM de_DE), the focused element after F10 is the named bar button (`'File' (ControlType.MenuItem)`,
  `'Datei' ...`), the arrow key right gives "Channel" / "Kanal". English does not change it. Again no element of type
  Menu was found in the process's windows while a menu was open.
- Event recording (DEC Q381 a), CI run 52595705688, all jobs green; a recorder of UI Automation's focus-changed,
  name-changed, window-opened and menu-opened events of the test process (throw-away branch). JavaFX 27.0.1.1 never
  raises menu-opened or menu-mode events on Windows (WinAccessible defines them, but no code raises them); it sends
  only focus-changed and property-changed events.
  - Our F10 (`menu.show()`), then the arrow key right, then Esc: no event at all. Windows is not told that the
    focus moved into the menu; the only new thing is the popup.
  - JavaFX's own F10 (the templates window, the control program), then Down: one event,
    `focus 'Einstellungen...' (ControlType.MenuItem) in '' (ControlType.Menu)`: the first entry, inside a Menu element
    WITHOUT a name. That Menu element is the popup's item list (unit test 1: its TEXT is null).
  - So two things are missing: the popup's Menu element has no name (Q379 a fixes that), and our F10 sends no focus
    event, so a screen reader is not led into the opened menu (Q382).
