# BUG3a Name the menus' popups: test list (DEC Q379 a, Q380 a, Q381 a, Q382 b, Q383 a, Q384 a; cause: the findings below)

Version 2 (after DEC Q382 b; P4a, tests 7, 10 and 12 as DEC Q383 a and Q384 a say). Version 1 (the owner's OK, 2026-12-29) was stopped by its P6; the findings are below.

## Proposals
- P1 One place for all three windows: `AccessibleViews.prepare` (stfu-ui-keys), which already names the bar's
  buttons (K2) and which the main window, the templates window and the control program's window all run.
- P2 What gets the name: when a menu of a prepared menu bar opens, the node with the role CONTEXT_MENU in its popup
  (the Menu element Windows sees, unnamed today) gets the menu's text as its accessible text (bound, so it follows
  the text). Public API only: the open popup windows (`Window.getWindows()`), the menu an entry of the popup belongs
  to (`MenuItem.parentMenu`), the node with `accessibleRole == CONTEXT_MENU` in the popup's scene.
- P3 Sub menus too (main window: "Mailversand", "Youtube-Account", the end action menu): a sub menu's popup gets the
  sub menu's text.
- P4 Our F10 (main window, DEC Q262 a) opens the first menu as today and then puts the focus on its first entry, the
  one the arrow key Down reaches (disabled entries and separators skipped, as JavaFX's Down does), so Windows gets a
  focus event (DEC Q382 b). It lives in stfu-ui-keys next to the menu keys, and MainController's F10 calls it. The
  templates window and the control program keep JavaFX's own F10 (mark the first menu, Down opens it).
- P4a (DEC Q383 a) Every popup of a menu bar that opens with the keyboard (F10, the arrow keys to the next menu or
  into a sub menu) gets the focus on its entry one pulse after it opens: the entry JavaFX focused (a sub menu's
  first), else the entry Down reaches. A menu opened with the mouse is not changed.
- P5 Nothing else changes: no other popup (a context menu of a list, a combo box's list) gets a name from this.
- P6 The Windows tests (Q380 a, Q381 a) are `MenuNamesWindowsIT` in stfu-adapter-ui, in the CI step that already runs
  real JavaFX windows (Windows and macOS; skipped on every system but Windows). They record the UI Automation events
  of the test process (focus changed with the element's parent, name changed) with a small C# class that PowerShell
  compiles itself (`Add-Type`, .NET Framework, nothing installed), while a test window with a menu bar like the main
  window's, in English ("File" with "Settings..." and the sub menu "Mail sending", "Channel"), is used with the keys.
  The tests of version 1 that ask for the focused element (6-8) are dropped: they passed without a fix.
- P7 RED on CI first: the final Windows tests run on the throw-away branch `spike/BUG3a-red-on-windows` before the
  fix and must fail there (no event after our F10; an unnamed Menu after JavaFX's F10 and Down). The step branch
  then gets each test with its fix in one commit (one red-green cycle). If a test passes without the fix, I stop and
  report.
- P8 Docs: docs/accessibility-guide.md line 15 says what F10 reads; README's accessibility section if it describes the
  menu bar. The owner's check by hand is part of the big Windows check (CS7).

## Tests
Unit tests, stfu-ui-keys (headless JavaFX, a shown window with a prepared menu bar):
1. A menu of the bar that is opened (`show()`) names its popup's item list with its text: the CONTEXT_MENU node in
   the popup answers TEXT with "Datei".
2. The next menu opened (as the arrow key right does) names its own popup: "Kanal", not "Datei".
3. A menu opened a second time (after it was closed) is still named.
4. A sub menu opened inside a menu names its popup with the sub menu's text: "Mailversand".
5. A context menu that does not belong to a menu bar (shown on a button) keeps its item list without a name.
6. Opening the first menu the way our F10 does puts the focus on its first entry: the popup's focus owner is the
   entry "Einstellungen...".
7. As Down (DEC Q384 a): a separator first is skipped; a disabled first entry is not skipped.

Unit test, stfu-adapter-ui `MainControllerTest` (KB2 test 9 extended):
8. F10 in the main window opens "Datei" with the focus on "Einstellungen...".

Integration tests, stfu-adapter-ui `MenuNamesWindowsIT` (Windows only, real window, UI Automation events):
9. Our F10: a focus event arrives on "Settings..." inside a Menu named "File" (today: no event).
10. Our F10, then the arrow key right: a focus event arrives inside a Menu named "Channel".
11. JavaFX's own F10, then Down: the focus event on "Settings..." is inside a Menu named "File" (today: '').
12. Our F10, then Down to "Mail sending" and the arrow key right: a focus event arrives inside a Menu named
    "Mail sending".

## Findings of version 2 (2026-12-29)
- Tests 1-6 and 8 green (2-5 passed with the fix of test 1 at once: the menu an entry belongs to covers the next, a
  reopened and a sub menu). Test 4 opens the sub menu with the keys: JavaFX opens a sub menu only so, not by
  `Menu.show()`.
- Windows, CI run 52608261725 (fix attempt 1, the Down in the same pulse as `show()`): test 11 green (`'Settings...'
  in 'File'`: the popups are named); tests 9, 10, 12 red: after our F10 no focus event at all.
- Timing, throw-away branch, CI run 52610549616: the Down in the same pulse as the popup opens never reaches Windows;
  one pulse later, or 150 ms later, it does; telling Windows about the focus again (`notifyAccessibleAttributeChanged`)
  does not help.
- CI run 52614286664 (fix attempt 2, the Down one pulse later): tests 9 and 11 green (`'Settings...' in 'File'` after
  our F10); every other job green.
- Tests 10 and 12 stay red: JavaFX's arrow key right to the next menu focuses no entry on purpose, and into a sub menu
  it focuses the first entry in the same pulse (both in JavaFX 27.0.1.1's sources: MenuBarSkin.moveToMenu,
  ContextMenuContent.showMenu). Q383. Test 7 contradicts P4 (JavaFX's Down does not skip disabled entries): Q384.

- After DEC Q383 a and Q384 a, CI run 52622105945, every job green: Windows tests 9-12 green, e.g. after the arrow key
  right `'YouTube account' in 'Channel'`, into the sub menu `'Mail sending' (Menu)` then `'Sign in' in 'Mail
  sending'`. Test 7 passed at once (JavaFX's Down focuses a disabled entry and skips a separator). Extra unit tests
  for P4a: the next menu, the sub menu (a focus change one pulse after it opens), a menu opened with the mouse.

## Findings of version 1
### Result of P6 (2026-12-29): the cause of BUG3.md is not shown; BUG3a is stopped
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
