# Progress
Last session: 2026-12-26: steps KB1 (shortcut table) and KB2 (main window menu and shortcuts) done, tags step-KB1,
step-KB2. 2519 tests green (mvn -o clean install); CI green on all 4 jobs (macOS rerun once: no runner, no step ran).
KB2: menu Datei, Kanal, Templates, Uploads, Hilfe / Support; Uploads entries call RunControlController.attach (via
fx:include main -> queue -> run-control); start/stop pairs are one entry; keys as accelerators, written "Strg+E"
by keys/MenuKeys (Q339 a), Cmd+, for Einstellungen on macOS; F10 opens Datei everywhere; F6-F8 and
Strg+PageDown/Up switch tabs; queue entry keys (Enter, F2, Del, Strg+Up/Down); Del in the archive;
keys/EscapeLeavesTextFields (only the speed limit Spinner so far; KB3 adds the text fields of other windows).
"Am Ende" is a group of its own. Phase AC sits after KB and before YT.
Q340 (a + b, owner): KB3 also adds shortcut tooltips, a "Tastenkürzel" overview, menu bars in two windows.
Not changed: watch() still lists the tree before registering (owner to decide whether that is worth a fix).
Next: KB3 (keyboard control of every other window), Gate: test list.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
