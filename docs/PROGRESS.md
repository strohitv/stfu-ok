# Progress
Last session: 2026-12-09, step D2 PostgreSQL blocked [!], after D1.
Waiting for answers to Q73-Q76 in docs/QUESTIONS.md:
- Q73 Testcontainers: no Docker or Podman on this machine; install, CI job.
- Q74 PostgreSQL password source before the credential store (E2).
- Q75 database selection file (location, keys).
- Q76 connection failure behavior, backups, pool size.
After the answers: record them in DECISIONS.md, set D2 back to [ ], then
work through D2 (no test-list gate). The schema V1 already notes the
generated id difference (INTEGER PRIMARY KEY vs identity column).
Branch step/d2-postgresql holds only the question commit (merged).
Last run (D1): mvn clean verify green: 555 unit tests, 18 ITs. No build
was run in this session (docs only).
