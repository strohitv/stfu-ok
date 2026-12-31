# Progress
Last session: 2026-12-29/31: CS7 first Windows run ([!]), BUG3-BUG5b, CS7a1-CS7a3, CS7b, Q397 answered, AC7 done.
Order (owner 2026-12-31): AC7 before CS7; then CS7 (the owner's Windows check), RN, TI, MG, YT without YT4, G, YT4, LR, H.
AC7 (DEC Q397): release notes are Markdown (`stfu-app/src/main/resources/release-notes/release-notes-<lang>.md`, none
written yet: the owner's), release assets `.md`; `MarkdownNotes` (commonmark-java 0.33.0) -> `NotesArea` (RichTextFX,
read-only, release-notes.css, `-stfu-notes-*` in every palette); links by click and Enter; "Im Browser öffnen" opens
the file on GitHub (`v<version>`, `main` for snapshots); javafx-web removed. Mock: sample notes in mock-release-notes/.
CS7b checklist (docs/test-lists/CS7b.md): W12 back in with the notes; Windows CI step "windows smoke" also checks the
browser button's name (MockWindowsSmokeIT test 27, Windows only).
Failsafe 3.6 ignores -DskipTests (needs -DskipITs); README lines 1284 and 3224 still say only -DskipTests.
Next: CS7 (Gate: stop, the owner): JARs from scripts/windows-test-jars.sh and mvn package of one commit.
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma); revoke the Google API key in
legacy-playlistservice/.../utils/ServiceUpdater.java:28. E13a release key (Q124), English notes (Q245), the notes'
text itself. Possible question: the Kotlin script editor (RichTextFX) is unreadable by screen readers too.
Main and tags not pushed.
