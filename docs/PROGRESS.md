# Progress
Last session: 2026-12-19: F17 and F18 merged (tags step-F17, step-F18), from the owner review.
Next step G1 (Windows build). H1 also writes the AI guide (X4).
F17: progress within a chunk (GoogleUploadPort streams 64 KiB pieces, at most every 500 ms);
QueueRepository.saveResumeData keeps the version (Z9: upload_resume already existed);
successful uploads stay in the queue and are archived (Q253 replaces SC7); an edit after
success reopens only the changed steps (Q254); categories/languages reload at start (Q255).
F18: ui/stfu.css via FxmlViews (10 px edges, grid gaps, bordered tab content), run buttons
exclusive (Q257), tool-column buttons one width, variables table, functions as read-only Kotlin,
settings groups left-aligned (Z10). Analysis: docs/analysis/11-layout-old.md.
Owner reviews: screenshots of every window, new texts templates.scripting.*, Z9, Z10.
CI glitch (one rerun): inotify race in NativeDirectoryChangeSourceIT (F17).
Schema version 12. Main and tags step-F6..F18 not pushed. OWNER (E13a): release key,
release-notes-de.html and release-notes-en.html (Q245).
