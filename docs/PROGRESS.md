# Progress
Last session: 2026-12-08, step A5 done (tag step-A5), merged into main.
Output: docs/analysis/05-autouploader-old.md: watcher events, filters,
video recognition, initial scan, path options; closest-path rule with tie
break, empty default template, duplicate check, ignore rules, move after
upload; end actions, wait-for-programs, start-times dialog, archive
operations; taskbar behavior.
Key findings: files are queued on the first event while still being
written; watcher Error/overflow is unhandled; recursive paths match files
outside them; the empty default template has no title; start-times global
block and "Eigener Starttag" have no effect; taskbar shows only Normal
state and stays full while waiting.
New for the owner: SC6-SC8 in docs/SPEC-CHANGES.md (none blocks A6).
No code, no tests in A5. Next step: A6 (template language, scripts,
scheduling).
