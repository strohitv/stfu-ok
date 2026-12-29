# BUG3: the menu bar names are still not read on Windows

Seen by the owner (2026-12-29, CS7 B1, English Windows 11, Narrator): F10 in the main window reads only "Menu", not
"Datei", "Kanal", ... The K2 fix of AC5 (2026-12-28, AccessibleViews.nameMenuButtons) did not help. The test JARs
were built after that fix.

## The likely cause (read in the JavaFX 27.0.1.1 sources; not seen on Windows)

- How Windows gets a name: WinAccessible answers UIA_NamePropertyId with the node's TEXT attribute.
- The K2 fix works for the buttons of the bar: MenuBarButton (role MENU) has a MenuButtonSkin, which is no
  LabeledSkinBase, so TEXT comes from Node.getAccessibleText(); K2 binds it to the menu's text. These buttons are
  read only while the reader's focus is on the bar itself (JavaFX's own menu-bar mode, no menu open).
- Our F10 is not that mode. DEC Q262 a: MainController's F10 filter calls `menuBar.menus.firstOrNull()?.show()`,
  so the first menu's popup opens at once and takes the focus. The popup's item list (ContextMenuContent.MenuBox) has
  the role CONTEXT_MENU (UIA "Menu" control type) and no text, so Narrator says "Menu". That fits what the owner
  heard; before K2 it was "Menu item".
- The arrow keys left and right open the next menu's popup, again without a name. The entries inside are read
  (AC5 K2).
- The templates window and the control program have no F10 filter of their own; there F10 is JavaFX's menu-bar mode,
  where the K2 names should be read. The owner's note does not say which windows were checked.

## Options

Q379 (the fix) and Q380 (how it is shown to work before the owner checks it).

## Later (BUG3a, 2026-12-29)
The Windows CI test of BUG3a did not confirm this cause: after F10 the focused element is the named bar button
("Datei"). What Narrator speaks "Menu" for is still open (docs/test-lists/BUG3a.md, Q381).
