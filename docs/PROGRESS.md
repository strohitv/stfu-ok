# Progress
Last session: 2026-12-09, step D1 done (tag step-D1), after C18.
D1 (spec/11, DEC Q67-Q72): module stfu-adapter-persistence. SQLite file in
the app data dir (stfu.database.file overrides), WAL, foreign keys, busy
timeout; startup check refuses in-memory; Flyway db/migration/{vendor},
backup (VACUUM INTO, newest 10) before migrating; schema V1. JdbcClient
repositories for accounts (new port), watch paths, templates (port gained
add), queue (+resume, one transaction), archive, playlists; TransactionPort
(archive and move back). ITs use real SQLite under target/it-db with a
seed in FakeOutboundAdapters; DatabaseRestartIT.
Not yet: PostgreSQL (D2), export and settings storage (D3); categories,
languages, app settings have tables only.
Next by plan order: - [ ] **D2 PostgreSQL**
Last run: mvn clean verify green: 555 unit tests (481 testkit, 53 persistence, 21 app), 18 ITs.
