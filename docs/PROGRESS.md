# Progress
Last session: 2026-12-29/31: CS7 first Windows run ([!]), BUG3-BUG5b, CS7a1-CS7a3, CS7b, Q397, AC7, RN1 done.
Order (owner 2026-12-31): AC7 before CS7; then CS7 (the owner's Windows check), RN, TI, MG, YT without YT4, G, YT4, LR, H.
RN1 (2026-12-31): docs/analysis/19-naming.md lists every "stfu" of the new app: 25 `stfu-*` modules (RN2:
`stfu-ok-*`, also CI -pl lists, scripts/windows-test-jars.sh, InstalledNotesPages.FOLDER, I18nQualityTest,
ReleaseJarIT), `stfu.*` keys, `STFU_*` variables, `stfu.db`/backups/`stfu-mock.db`, two texts, thread names.
Answered (DEC "Answers to the RN1 questions"): `stfuok.*`/`STFUOK_*`, `stfu-ok.db`, new credentials mark,
"STFU-OK" in every text; nothing for old data (after RN3 rename the owner's files by hand, asked first).
AC7 (DEC Q397): release notes are Markdown (`stfu-app/src/main/resources/release-notes/`, none written yet: the
owner's); "Im Browser öffnen" opens them on GitHub; javafx-web removed.
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
Next: CS7 (Gate: stop, the owner): JARs from scripts/windows-test-jars.sh and mvn package of one commit.
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245), the notes'
text. Main and tags not pushed.
