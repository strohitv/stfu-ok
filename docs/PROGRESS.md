# Progress
Last session: 2026-12-29/2027-01-01: CS7 first Windows run ([!]), BUG3-BUG5b, CS7a1-CS7a3, CS7b, Q397, AC7, RN1, RN2 done.
Order (owner 2026-12-31): AC7 before CS7; then CS7 (the owner's Windows check), RN, TI, MG, YT without YT4, G, YT4, LR, H.
RN1/RN2 done (DEC "Answers to the RN1 questions": `stfuok.*`/`STFUOK_*`, `stfu-ok.db`, "STFU-OK" in texts).
BUG6 [!] on branch step/BUG6-focus-uia (pushed, not merged): the cause was a second notes window. Every window from
the main window is now modal over it ("Playlistservice" apart), the start steps run once the main window shows, a
tick's check box is named by its row. CI run 53182714776: all green but Windows, where only the smoke test's Tab check
fails in "Neue Funktionen" (the notes area is a nameless Pane in UI Automation): Q406. Test 27 is green.
Then RN3 (test list drafted in the session scratchpad, not shown yet; to be written to docs/test-lists/RN3.md).
Untracked spike stfu-ok-adapter-ui/src/test/kotlin/spike/ (2026-12-18): never commit it.
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
After RN: CS7 (Gate: stop, the owner): JARs from scripts/windows-test-jars.sh and mvn package of one commit.
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245), the notes'
text. Main and tags not pushed.
