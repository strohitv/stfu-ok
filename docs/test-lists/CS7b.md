# CS7b Make sure the big Windows check works: test list (DEC Q378, "Answers before the CS7b test list": Q393 c, Q394 a, Q395 a)

The big Windows check (CS7) is one session with the mock JARs. Before the owner gets its list, every item is shown to
work: one smoke pass per window on the Windows CI runner (Q393 c), the details as JavaFX tests on every system, and
what no machine can check stays "by hand" with what CI checked for it (Q394 a). What it covers: the rest of CS7 (A3-A7
the C# template with the owner's old installation, B4 every window at 200 %, B5 the taskbar progress), the whole AC5
list (W1-W15 of stfu-ok, C1-C3 of the control program, its nine points per window), and the checks of BUG3a (menu
names), BUG4 (Legacy C# recheck), BUG5a (windows inside the screen) and BUG5b (the settings pages).

## Proposals
- P1 The checklist itself goes into this file, section "The checklist", once the tests below are green: for each
  window its way in (menu, key, button), what to check (AC5's nine points, then the window's own items), and per item
  either "CI: <test>" or "by hand: <why>, CI checked: <what>". Preparation: the three JARs of one commit (Q395 a:
  `scripts/windows-test-jars.sh` and `mvn package`), Java 25, three small video files, the old stfu installation's
  folder, a screen reader.
- P2 The proof that every window opens in the mock, which CS7's first run lacked (the windows needed a signed-in
  channel): `MockWindowsIT` in stfu-ok-mock starts the mock with its windows on JavaFX's headless platform, waits for
  the test channel to be signed in, and opens each window of W2-W13 from its menu entry, key or button, as the list
  will say. A window that does not open is fixed first, with a test (CLAUDE.md), or the item is left out with its
  reason.
- P3 The Windows smoke pass (Q393 c): `MockWindowsSmokeIT` in stfu-ok-mock, on the Windows CI runner only (real
  windows): each window of P2 opened the same way, then its title and the name of the control with the focus are read
  over UI Automation (uia/record.ps1 and the focused-element query of BUG3a) and must not be empty. `ControlSmokeIT`
  in the control program does the same for C1 and C2, connected to `stfu-ok-playlistservice-mock` started in-process.
- P4 The playlist service side (W13, C1-C3): `ControlWithServiceMockIT` in the control program starts the service
  mock in-process and the control program's window connected to it: the state "läuft", the test channel with its
  three playlists in W13, the task dialog "Neu ...", a task "Sofort" that ends done.
- P5 The upload items (W1 queue, B5): `MockUploadIT` in stfu-ok-mock: a video added with "Videos hinzufügen" to the
  signed-in test channel is uploaded by the mock's timed upload and ends finished; the taskbar progress port is given
  the progress on the way (the fake taskbar records it). The bar on the taskbar itself stays "by hand".
- P6 The C# items A3-A7: the Windows CI runner already builds and runs the C# host with Roslyn 1.3.2 from NuGet in a
  folder laid out like an old installation (CS4, CS5). `MockLegacyCSharpIT` (Windows CI only) points the mock's Legacy
  C# Support at such a folder and queues a video with a C# template ("<<< filename.ToUpper() >>>"): the title holds
  the C# result. With the owner's own installation it stays "by hand".
- P7 Points no machine can check (Q394 a), each marked "by hand" with its CI part: what Narrator or NVDA speaks (CI:
  the name and type UI Automation gets), the look in high contrast and at 200 % (CI: the palettes' contrast audit, the
  window inside the screen), the taskbar bar (CI: the progress given to the taskbar port), the C# run with the owner's
  installation (CI: P6), the tray with Win+B (CI: the tray menu's entries, KB4).
- P8 CI: the Windows job gets a step for the two smoke ITs and `MockLegacyCSharpIT` (as the existing "desktop ui
  integration tests" step); the headless ITs run in the Linux job's `verify`.
- P9 Two windows are only checked as far as they open: W11 "Anmelden mit Google" (the mock signs in at once, the
  dialog closes by itself) and "Kanal hinzufügen" in W13 (CS7a3 P7: Google's real page). Their texts are checked by
  the existing view tests.

## Tests
stfu-ok-mock, headless (every system):
1. `MockWindowsIT`: after the start the test channel is signed in, and the menu entries "Templates...",
   "Template-Papierkorb...", "Pfade...", "Playlists..." and "Playlistservice..." are enabled.
2. `MockWindowsIT`: each of W2-W13 opens from its way in, with its title (one test per window or a table of them).
3. `MockUploadIT` (P5): a video added and uploaded by the mock ends finished, and the taskbar port got its progress.

stfu-ok-playlistservice-control, headless:
4. `ControlWithServiceMockIT` (P4): connected to the service mock, the window says "läuft", W13 shows the test channel
   and its three playlists, "Neu ..." opens the task dialog, and a task "Sofort" ends done.

Windows CI only (real windows, UI Automation):
5. `MockWindowsSmokeIT` (P3): for each window of test 2, its title and the focused control's name reach UI Automation.
6. `ControlSmokeIT` (P3): the same for C1 and C2.
7. `MockLegacyCSharpIT` (P6): a C# template's block gives its result in the video's title with Roslyn from NuGet.

The checklist (P1) is written after tests 1-7 are green; every item names its test or why it is "by hand".

## Deviations from the list (while building, 2026-12-30)
- Test 4 creates its task through the control program's client, not through the dialog "Neu ...": the dialog is
  covered by the window module's tests (stfu-ok-playlistservice-window). The service mock runs as its own process
  (its JAR), as it does on Windows.
- Test 6 is called `ControlWindowsSmokeIT` (one name pattern for the Windows-only run). Tests 5-7 run in the Windows
  CI step "windows smoke" (failsafe execution `windows-smoke`), not in the default `verify`.
- Test 7 uses CS4's `HostFixture` (shared as a test JAR); `MockLegacyCSharpIT` runs in the same Windows step.
- Test 5 found five windows whose focused control had no name (DEC Q396 a, fixed here): every list and table is now
  named (by its tied label, `AccessibleViews`, or its own a11y text) and the audit asks for it; a table row is read by
  its cells' texts (`CellsNamedRow`), a program's tick by its row (`RowNamedCheckBoxCell`); the release notes open on
  "Schließen". `KeyProbe` sends a whole keystroke (press and release).
- Left out with its reason: AC5 W12 "the notes can be read line by line": the notes' WebView is not in Windows' UI
  Automation tree, a screen reader cannot read them (Q397). Back in after AC7 (DEC Q397), as the W12 row says.

## The checklist
One Windows session, Windows 11, Java 25, keyboard only during a window's check, a screen reader (Narrator or NVDA,
note which and its version). Findings as in AC5.md section 1: `<item> | reader + version | heard | expected`.

### 0 Preparation
- [ ] Build on Linux from one commit: `scripts/windows-test-jars.sh` (gives `stfu-ok-mock-windows-test.jar`,
      `stfu-ok-playlistservice-control-windows-test.jar`) and `mvn package` (gives
      `stfu-ok-playlistservice-mock/target/release/stfu-ok-playlistservice-mock.jar`, one JAR for every system).
- [ ] Copy the three JARs, three small video files (any .mp4) and the folder of your old stfu installation.
- [ ] Start `java --enable-native-access=ALL-UNNAMED -jar stfu-ok-mock-windows-test.jar`. It is signed in to
      "stfu-ok Testkanal (Mock)" at once, every title ends with "(Mock)", it uses its own database (`stfu-mock.db`),
      nothing leaves the computer. CI: `MockWindowsIT` (test 1).
- [ ] The control program: "Einstellungen ...", "Der Playlistservice auf diesem Computer", the program
      `stfu-ok-playlistservice-mock.jar`, a new empty folder; "Starten". CI: `ControlWithServiceMockIT` (test 4).

### 1 The nine points of every window (AC5.md section 1)
Each window of section 2: 1 opening (title, then the focused control), 2 order, 3 no trap, 4 name, 5 role and value,
6 help, 7 on focus, 8 on input, 9 leaving. CI checked point 1 on Windows for every window of section 2 (except W7,
W11, W14, W15, C3): the title and a named focused control reach UI Automation (`MockWindowsSmokeIT`,
`ControlWindowsSmokeIT`, tests 5-6); points 2-9 by hand (what the reader speaks), CI: the names of every control
(`AccessibilityReportTest`, `SymbolButtonNamesTest`, `ListEntryNamesTest`, lists, tables and rows:
`AccessibleViewsTest`, `AccessibilityAuditTest`), the views in every locale
(`ViewsInPseudoLocaleTest`).

### 2 The windows (AC5.md section 2, its items unchanged)
| Window | Way in | CI |
|---|---|---|
| W1 Main window | the start | tests 1, 3; menu names `MenuNamesWindowsIT` (BUG3a) |
| W2 Einstellungen | Datei > Einstellungen... | tests 2, 5; pages `SettingsPagesTest` (BUG5b) |
| W3 Templates | Templates > Templates... | tests 2, 5 |
| W4 Template-Papierkorb | Templates > Template-Papierkorb... | tests 2, 5 |
| W5 Pfade | Templates > Pfade... | tests 2, 5 |
| W6 Videos hinzufügen | "+" in the queue | tests 2, 5 |
| W7 Details bearbeiten | a queue entry, F2 | by hand: needs a queue entry; CI: `EditVideoDialogsTest`, `VideoDetailsEditorTest` |
| W8 AutoUploader mit Startzeiten | Uploads > AutoUploader mit Startzeiten... | tests 2, 5 |
| W9 Programme wählen | "..." next to "Programmenden abwarten" | tests 2, 5 |
| W10 Playlists | Kanal > Playlists... | tests 2, 5; the three test playlists |
| W11 Anmelden mit Google | Kanal > Youtube-Account | only that it opens (P9): the mock signs in at once and the window closes by itself |
| W12 Tastenkürzel, Neue Funktionen | F1, Hilfe / Support | tests 2, 5; the notes (AC7): the mock's sample notes look right (headings, lists, code, quote, links underlined), a link opens by a click and by Enter with the caret inside it, "Im Browser öffnen" (Shift+Tab from "Schließen") shows them on GitHub and the screen reader reads them there; CI: `MockWindowsSmokeIT` (the button's name), `NotesAreaTest`, `NotesAccessibilityTest` |
| W13 Playlistservice | Kanal > Playlistservice... | tests 2, 4, 5; "Kanal hinzufügen" not (P9: Google's real page) |
| W14 Questions and messages | as AC5.md | by hand; CI: `CloseDialogsTest`, `ErrorTextsTest` |
| W15 Tray | Win+B | by hand; CI: `AppTrayMenuTest`, `TrayMenuTest` |
| C1 Control program | its start | test 6 |
| C2 Its Einstellungen | "Einstellungen ..." | test 6 |
| C3 Its tray and closing | as W14, W15 | by hand; CI: `TrayMenuTest` |

### 3 The rest of CS7
- [ ] A1-A2 (passed in CS7) once more with BUG4: Settings, page "Legacy C# Support", choose your old installation's
      folder: the check runs again by itself after the folder dialog and after Enter in the field (DEC Q385 a);
      a wrong folder gives the red "⚠" message. CI: `SettingsControllerTest`, `SettingsModelTest`.
- [ ] A3-A7 by hand with your own installation: a template with Legacy C# Support (expert mode), C# blocks in its
      fields, a video queued with it shows the C# results, a script that runs too long ends after the script
      timeout with a warning, closing the app ends the C# hosts. CI: `MockLegacyCSharpIT` (test 7, a C# block's
      result in the title with Roslyn 1.3.2 from NuGet), `LegacyCSharpScriptPortContractIT`,
      `FolderLegacyCSharpRuntimeIT`, `LegacyCSharpSessionIT`.
- [ ] B1 (BUG3a, English and German Windows): F10, the reader reads each menu of the bar by its name, in W1, W3,
      W13. CI: `MenuNamesWindowsIT` (the names reach UI Automation, with the focus lead-in).
- [ ] B4 200 % and BUG5a: every window of section 2 fits the screen (no title bar out of reach, the save buttons
      reachable); a window that does not fit scrolls; the main window keeps room for 2 queue entries and 2 watched
      paths, 5 rows of videos not to upload (DEC Q388 a). CI: `FitToScreenTest`, `InitialBoundsTest`,
      `MainControllerTest`, `ShortcutsDialogsTest`, `ReleaseNotesDialogsTest`.
- [ ] B5 by hand: queue the three videos, "Warteschlange starten": the taskbar button shows the progress (about
      10 s per video) and it is gone when the queue ends. CI: `MockUploadIT` (test 3, the progress given to the
      taskbar port), `WindowsTaskbarProgressTest`.
- [ ] BUG5b: the settings of both programs, headings on the left, the chosen page on the right; Tab and the arrow
      keys reach every page. CI: `SettingsPagesTest`.

### 4 Also on Windows (AC5.md section 4)
- [ ] "Darstellung" in both programs, Windows' high contrast (B2, B3 passed in CS7; once more with the mock):
      by hand for the look; CI: `PalettesTest`, the contrast audit of `AccessibilityReportTest`.
