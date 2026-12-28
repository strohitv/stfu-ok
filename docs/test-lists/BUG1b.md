# BUG1b The tray menu over com.canonical.dbusmenu: test list (DEC Q371 a, Q345 a; follows BUG1a)

## Proposals
- P1 Scope: the right-click menu of the StatusNotifierItem of BUG1a, for both programs, with the entries they already
  hand to `AppTray.install` (stfu-ok: Q345; the control program: "Fenster öffnen", "Starten", "Stoppen",
  "Logverzeichnis öffnen", "Beenden"). Nothing changes in the entries, their texts or their actions, and nothing
  changes on Windows and macOS (AWT).
- P2 `SniAppTray` exports a second object, `/MenuBar`, with the interface `com.canonical.dbusmenu` (protocol version 3)
  on the same connection, and the item gets the property `Menu` = `/MenuBar` (ItemIsMenu stays false, so a left
  click still opens the window and a right click shows the menu; Plasma draws it itself).
- P3 The menu's layout: the root has id 0 and `children-display` "submenu"; each entry is an item with the ids 1, 2,
  ... in its order, with `label`, `enabled` and `visible` true. `GetLayout` builds it from the menu function each time
  it is asked, so it always shows the current state; the ids of that layout are the ones a click refers to.
- P4 A label's "_" is doubled: in dbusmenu a single "_" marks the access key and is not shown (no label has one today;
  a later text with one would otherwise lose it).
- P5 A click (`Event` with "clicked", also inside `EventGroup`) runs the entry's action on the D-Bus thread, as the AWT
  menu ran it on the AWT thread; both programs already hand their actions to the JavaFX thread where needed. Other
  events ("hovered", "opened", "closed") and unknown ids do nothing.
- P6 `refreshMenu` raises the layout's revision and sends `LayoutUpdated(revision, 0)`, so the host asks again;
  `AboutToShow` answers false (the menu is current already), `AboutToShowGroup` gives empty lists.
- P7 The rest of the interface, as Plasma may call it: `GetGroupProperties`, `GetProperty`, and the properties
  `Version` 3, `TextDirection` "ltr", `Status` "normal", `IconThemePath` empty.
- P8 SniAppTrayIT stays Linux only (BUG1a); its fake host calls the menu as Plasma does.

## Tests
- [x] 1 After `install` the item's `Menu` property is the object path `/MenuBar`, also in GetAll (SniAppTrayIT).
- [x] 2 `GetLayout(0, -1, [])` gives the root (id 0, "children-display" "submenu") and one child per entry, in order,
      with its id, label and enabled; a "_" in a label comes doubled.
- [x] 3 `Event(id, "clicked", ...)` runs that entry's action once; "hovered", "opened" and "closed" and an unknown id
      run nothing and give the host no error; `EventGroup` runs the clicked ones and gives back the unknown ids.
- [x] 4 `refreshMenu` sends `LayoutUpdated` with a higher revision and parent 0; the next `GetLayout` has that
      revision and the new labels and enabling; a click then runs the new entry's action.
- [x] 5 `AboutToShow(0)` is false, `AboutToShowGroup` gives empty lists; `GetGroupProperties` and `GetProperty` give
      the same properties as the layout.
- [x] 6 The menu object's properties: Version 3, TextDirection "ltr", Status "normal", IconThemePath empty (Get and
      GetAll).
- [ ] 7 By hand (owner, Plasma 6.8 Wayland): in both programs a right click on the icon shows the menu with the
      entries of P1; the start and stop entries follow the run state; each entry does what it says; one left click
      still opens the window. Open for the owner. Opus checked 2026-12-28 on Plasma 6.8.3 Wayland with a throw-away
      program (never committed): busctl reads the item's Menu ("/MenuBar") and the layout with the signature
      u(ia{sv}av), and an Event "clicked" from busctl runs the entry (D-Bus calls, not a real right click).
- [x] 8 Done: full build green, CI green on every job, README (the menu on Linux), PLAN BUG1b ticked.
