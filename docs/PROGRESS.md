# Progress
Last session: 2026-12-29: CS7 first run by the owner on Windows; CS7 is [!] (tags up to step-PS11).
CS7 results: docs/test-lists/CS7.md. A1, A2, B2, B3 ok. A3-A7, B5 and most of B4 were impossible: the templates
window (and template bin, paths, playlists) needs a signed-in channel, and there is none before phase YT
(MainController.kt:95-98). Never again a check by hand with items that need a sign-in.
New bugs in PLAN: BUG3 (K2 still open: Narrator says only "Menu"), BUG4 (Legacy C# check not rerun after a new
folder), BUG5 (windows taller than the screen, settings at 100 % too; main list does not shrink).
DEC "Answers after CS7": Q376 (c); CS7a: a mock JAR (fake YouTube) next to every snapshot JAR, regular JAR kept;
BUG5 is general (any scaling). Open: Q377 (settings layout), Q378 (AC5b with the mock JAR). Next: owner's call.
Order (owner 2026-12-28): CS, RN, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs for Windows: rebuild for the next Windows check (swap the Windows JavaFX JARs into the boot JARs).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
