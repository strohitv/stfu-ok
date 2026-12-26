# Progress
Last session: 2026-12-26: KB1, KB2, KB3 done (tags step-KB1, step-KB2, step-KB3). 2563 tests green (mvn -o clean
install); KB3's last CI run green on all 4 jobs (two macOS-only test fixes and one Windows timing flake fixed before).
KB3 (one step, owner): new module stfu-ui-keys (WindowKeys, MenuKeys, MenuEntries, EscapeLeavesTextFields, Questions;
test-jar with Keys/KeyProbe). Keys in the FXML (shortcut, shortcutFor, shortcutMac), tooltips name them, Esc leaves
text fields, list keys not in text fields, "Nein" default in questions that are hard to undo (Q341 a), menu bars in
the templates (Q342 b) and playlist service windows (Q343 a), overview "Tastenkürzel" with F1 from ui/shortcuts.txt,
checked against the views (Q344 a). Changed from the KB1 table: Strg+G in the playlist service window is "Erneut
versuchen" while the task table has the focus, else "Erneut verbinden" (that button is always shown).
Fix in passing: AccessKeyAndVersionTest no longer depends on a 300 ms timeout (Windows CI flake).
Not changed: watch() still lists the tree before registering (owner to decide whether that is worth a fix).
Next: KB4 (window details), Gate: test list.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
