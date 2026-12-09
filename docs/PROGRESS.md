# Progress
Last session: 2026-12-10, step D3 Export and settings blocked [!], after D2.
Waiting for answers to Q77-Q82 in docs/QUESTIONS.md:
- Q77 which settings are stored (AutoUploader, Updater, PlaylistService?).
- Q78 invalid or unknown stored settings.
- Q79 export scope (all accounts?), trigger, permission tag, atomic write.
- Q80 export content (no resume data, no caches?).
- Q81 JSON library and module (Jackson 3 in stfu-adapter-export?).
- Q82 where the import and move proposals go; may I read analysis/08.
After the answers: record them in DECISIONS.md, set D3 back to [ ], then
work through D3 (no test-list gate) on branch step/d3-export-settings,
which holds only the question commit (merged).
Last run (D2): mvn clean verify green: 571 unit tests, 71 ITs. No build
was run in this session (docs only).
