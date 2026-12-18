# Progress
Last session: 2026-12-18 (owner away, DEC Y1): F12, F14, F15, F13 merged (tags step-F12..F15).
The F phase is complete; next step G1 (Windows build). H1 also writes the AI guide (X4).
F12: quit question, "Logverzeichnis öffnen", single instance (instance.sock), window close
keeps the app running (BackgroundHint once), SingleInstanceIT.
F14: TemplateBinPort/Service, templatebin/ dialog, menu "Verwalten > Template-Papierkorb...".
F15: completion/ ScriptCompletion + CompletionPopup in the templates window.
F13: *_en bundles for every module; setting ui.language (both DBs, export); UiLanguage.atStart
(stored, else German on a German system, else English); desktop texts, mails, sign-in page,
release notes and update notes follow it; settings group "Sprache" + restart hint.
Opus decisions to review: Z1-Z7 in DECISIONS.md. DesktopUiIT now checks Q241, not "German only".
Owner reviews: all *_en.properties texts, README glossary (F13).
CI glitches (one rerun each): inotify race, Maven Central POM, macOS runner cancelled.
Schema version 12. Main and tags step-F6..F15 not pushed. OWNER (E13a): release key,
release-notes-de.html (and release-notes-en.html, Q245).
