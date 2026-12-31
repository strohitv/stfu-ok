# CS7: check by hand on Windows (owner, 2026-12-29)

Windows 11, English. Test JARs from main after PS11. Checklist: stfu-ok-app/target/windows-checks.md (not in git).

## Why most items could not be run

The checklist asked for things that need a signed-in YouTube channel, and there is none before phase YT. In the main
window, "Templates", the template bin, "Pfade" and "Playlists" stay disabled until a channel is signed in
(MainController.kt:95-98). So A3-A7, B5 and most of the windows of B4 could not be opened. That was a planning
mistake: the checklist should have been checked against this before the owner had to start Windows.

## Results

| Item | Result |
|---|---|
| 0 Preparation | ok |
| A1 Settings, group "Legacy C# Support", folder, check passes | ok, but see F2 |
| A2 Wrong folder, red "⚠" message | ok |
| A3-A7 Templates window, C# scripts, queue, timeout, closing | not possible: needs a signed-in channel |
| B1 K2, menu bar names (F10, Narrator) | **fails**: seen "Menu" (English Windows), expected "Datei", "Kanal", ... |
| B2 "Darstellung" in both programs | ok |
| B3 Windows' high contrast | ok |
| B4 200 % | mostly ok, see F3; most windows not possible: need a signed-in channel |
| B5 Taskbar progress | not possible: needs a signed-in channel |

## Findings

- F1 (B1, K2 still open) The menu bar names are still not read. Narrator says only "Menu" for the menus of the bar.
  The owner's Windows is English. The control program and the templates window were not reported separately.
- F2 (A1) The Legacy C# Support requirements are not checked again after a new folder is chosen. The answer changes
  only when the settings window is opened again. The owner: reopening is a no-go; an automatic check after a changed
  folder is preferred, a "check again" button only if that is not possible.
- F3 (B4) Windows taller than the screen (at any scaling: the settings window at 100 % too, owner 2026-12-29):
  - the settings window: its height is not limited, it does not fit the screen, and the save button can only be
    reached after resizing it by hand;
  - the keyboard shortcuts window and the "new features" window are taller than the screen, and their title bar
    cannot be reached;
  - the main window does not shrink its list of items at all.
- F4 (owner request) The settings window gets a new layout: the group headings as a list on the left, the chosen
  group's content on the right (like the owner's example https://i.sstatic.net/Dh4n8.png). Questions: Q377.

## What is left of CS7

A3-A7 (and B5, the rest of B4) need a signed-in channel. They run with a Windows test JAR with a mocked YouTube
account (step CS7a, DEC Q376).
