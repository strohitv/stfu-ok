# Progress
Last session: 2026-12-18: F12-F16 merged (tags step-F12..F16); F16 live language change.
The F phase is complete; next step G1 (Windows build). H1 also writes the AI guide (X4).
F12: quit question, logs folder, single instance (instance.sock), runs on after window close.
F14: TemplateBinPort/Service, templatebin/ dialog, menu "Verwalten > Template-Papierkorb...".
F15: completion/ ScriptCompletion + CompletionPopup in the templates window.
F13: *_en bundles for every module; setting ui.language (both DBs, export); UiLanguage.atStart
(stored, else German on a German system, else English); settings group "Sprache".
F16: UiMessages.switchTo at "Speichern"; main view rebuilt in place (same tab), StartSteps
once; adapters read the current language; release notes close, update offer reopens (Z8).
Opus decisions to review: Z1-Z8 in DECISIONS.md. DesktopUiIT now checks Q241, not "German only".
Owner reviews: all *_en.properties texts, README glossary (F13).
CI glitches (one rerun each): inotify race, Maven Central POM, macOS runner cancelled.
Schema version 12. Main and tags step-F6..F16 not pushed. OWNER (E13a): release key,
release-notes-de.html and release-notes-en.html (Q245).
