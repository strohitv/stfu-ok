# BUG5 Windows taller than the screen, new settings layout: test list (owner 2026-12-29, CS7 F3, F4, DEC Q377)

Seen by the owner (CS7 B4): the settings window is taller than the screen also at 100 % (its "Speichern" out of
reach); at 200 % the keyboard shortcuts window and the "Neue Funktionen" window are taller than the screen and their
title bar cannot be reached; the main window's list does not shrink at all. DEC Q377: both programs' settings get the
layout "group headings as a list on the left, the chosen group on the right" (the owner's example
https://i.sstatic.net/Dh4n8.png), as part of BUG5.

Cause (read in the code): a window opens at its content's preferred size, and nothing keeps it inside the screen
(only the main window is placed on the usable area, StageHostFrame). Reflow (AC4) puts every window's content in a
ScrollPane, but keeps the content at least at its preferred height (`minHeight = USE_PREF_SIZE`, so no text is
cut): main.fxml asks for 720 px, shortcuts.fxml for 560 px, release-notes.fxml for 520 px, and the settings view is
as tall as all its seven groups together.

## Proposals
- P0 Split into two steps, as the plan allows: BUG5a (P1-P3: every window fits the screen, the main window's lists
  shrink) and BUG5b (P4-P9: the settings layout in both programs). Each with its own branch, CI run and tag; this one
  test list for both.
- P1 One rule for every window (Stage) of both programs, installed once next to Reflow in stfu-ui-keys
  (`FitToScreen.install`, over `Window.getWindows()` like Reflow): when a window is shown, it is made no wider and no
  taller than the usable area of the screen it opens on (`Screen.getScreensForRectangle`, `visualBounds`: without the
  taskbar), and moved so that it lies on that area, its title bar included. Its content then scrolls (Reflow). A
  window that fits keeps its size and place. Alerts and other JavaFX dialogs (DialogPane) are not changed: they are
  small and size themselves.
- P2 The main window: its view no longer asks for a height of 720 px, and the lists of its tabs ask for room for 5
  rows (the queue and the watched paths for 2 entries, DEC Q388 a: an entry is about 90 px) and grow with the window. So in a short window
  (200 %, a small screen) the lists get shorter first, and the window scrolls only when 5 rows do not fit.
- P3 The keyboard shortcuts window and the "Neue Funktionen" window keep their preferred size where it fits; P1
  makes them fit the screen, and their list or text scrolls.
- P4 The settings layout is one reusable fx:root component in stfu-ui-keys (`SettingsPages`), used by both programs:
  on the left a list of the group headings, on the right the chosen group's content in its own ScrollPane, below both
  "Speichern" and "Abbrechen", always visible. The groups stay written in each program's FXML as they are (each
  TitledPane becomes a page with the same heading and content), so no setting moves.
- P5 Opened, the dialog shows the first page with the list focused. The arrow keys in the list show the chosen page
  at once; Tab goes from the list into the page and on to the buttons; Strg+Bild ab and Strg+Bild auf (Ctrl+Page
  Down/Up) show the next and the previous page from anywhere in the dialog, as the tabs do (DEC Q337 a). Enter still
  saves and Esc still cancels (DEC Q385 a).
- P6 For screen readers: the list has a name ("Bereiche der Einstellungen", "Settings sections"), each entry is read
  with its heading, and the page reads its heading as its name; the audit of phase AC runs over both new views.
- P7 A group that is not shown today is not listed (Legacy C# Support off Windows). The dialog's width fits the
  list and the widest page; its height that of the tallest page, then P1.
- P8 A refused save shows its message as today. When the message belongs to a field (the checks of "Ordnerüberwachung",
  the folder of Legacy C# Support), the page of that field is shown with the field focused.
- P9 The existing tests that look up the TitledPanes of the settings views look up the pages instead (same
  checks, no test dropped). README (settings, accessibility), docs/accessibility-guide.md (how to move through the
  settings). The owner's check by hand is part of the big Windows check (CS7).

## Tests
BUG5a, stfu-ui-keys `FitToScreenTest` (headless JavaFX, the usable area given by the test):
1. A window larger than the usable area is made as wide and as tall as the area when it is shown.
2. A window that would open partly off the area (above its top, left of it) is moved onto it, title bar included.
3. A window that fits keeps its size and place.
4. A window opened later is covered too (installed over the program's windows, as Reflow).
5. An Alert is not changed.

BUG5a, stfu-adapter-ui:
6. `StageHostIT` (real window, Windows and macOS CI): a window taller than the screen opens inside the screen's
   usable area.
7. `MainControllerTest`: the main view shown in a short window (960 x 485, a maximized window on a 1920 x 1080 screen
   at 200 %, DEC Q388 a): the queue list is shorter than in a tall one and has room for at least 2 entries; the
   window's content does not scroll vertically.
8. The shortcuts window and the "Neue Funktionen" window, given a usable area of 640 x 512, open inside it.

BUG5b, stfu-ui-keys `SettingsPagesTest`:
9. The headings of the pages are listed in their order; opened, the first page is shown and the list is focused.
10. Choosing a heading (arrow keys) shows its page and only that page.
11. A page that is not visible (as Legacy C# Support off Windows) has no entry.
12. Strg+Bild ab / Strg+Bild auf show the next / previous page, also from inside a page.
13. The buttons stay visible in a short dialog: the page scrolls, not the buttons.
14. Screen reader: the list's name, each entry's heading, the page's name are the texts of P6.
15. `showPageOf(node)`: shows the page that holds the node and focuses it (P8).

BUG5b, stfu-adapter-ui `SettingsControllerTest` and the control program's `ControlSettingsPaneTest`:
16. stfu-ok: the pages "Ordnerüberwachung", "Templates", "Aktion am Ende", "Updates", "Playlistservice", "Oberfläche",
    and on Windows "Legacy C# Support" last; every existing settings test passes on the pages.
17. stfu-ok: a refused save of a watching value shows "Ordnerüberwachung" with the field focused.
18. Control program: the pages "Playlistservice", "Desktop", "Oberfläche"; its existing settings tests pass.
19. The accessibility audit over both settings views passes (no control without a name, labels tied, contrast).

## Findings while building BUG5b (2026-12-30)
- A button's key on a page that is not shown does not fire (Strg+O "...", Strg+T "Verbindung testen"), as on a tab
  that is not shown (DEC Q337 a); KB3's key test shows the page first. Enter on a focused button presses that button,
  not "Speichern"; the key test gives the focus back to the list first, as when the dialog opens.
- BUG4's test 9 shows the page "Legacy C# Support" first and leaves the field to the list (a field on a page that is
  not shown cannot get the focus).
- stfu-ui-keys needs javafx-fxml at run time now (it was a test dependency), for the fx:root component.
- Test 19 audits each page while it is shown (the cut-text check sees only shown texts).
