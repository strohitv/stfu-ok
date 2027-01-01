# Progress
Last session: 2026-12-29/2027-01-01: CS7 first Windows run ([!]), BUG3-BUG5b, CS7a1-CS7a3, CS7b, Q397, AC7, RN1, RN2 done.
Order (owner 2026-12-31): AC7 before CS7; then CS7 (the owner's Windows check), RN, TI, MG, YT without YT4, G, YT4, LR, H.
RN1: docs/analysis/19-naming.md lists every "stfu" of the new app. RN2: the 25 `stfu-*` modules are `stfu-ok-*`
(folders, artifactIds, CI -pl lists, scripts, InstalledNotesPages.FOLDER, README); thread `stfu-core` left for RN3.
Untracked spike stfu-ok-adapter-ui/src/test/kotlin/spike/ (2026-12-18): never commit it.
Answered (DEC "Answers to the RN1 questions"): `stfuok.*`/`STFUOK_*`, `stfu-ok.db`, new credentials mark,
"STFU-OK" in every text; nothing for old data (after RN3 rename the owner's files by hand, asked first).
RN2 merged with AC7 test 27 red on the Windows runner (DEC Q403 a): BUG6 next (UI Automation keeps "Schließen"
after Shift+Tab; JavaFX never sees its window focused there), then RN3 (test list drafted, not shown yet).
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
Next: CS7 (Gate: stop, the owner): JARs from scripts/windows-test-jars.sh and mvn package of one commit.
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245), the notes'
text. Main and tags not pushed.
