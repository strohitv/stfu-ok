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
