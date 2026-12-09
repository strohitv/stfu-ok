# Progress
Last session: 2026-12-10, step D2 PostgreSQL done [x], merged, tag step-D2.
Q73-Q76 answered (all option a) and recorded in DECISIONS.md.
- PostgreSQL V1 schema (identity ids), every JDBC contract and the migration
  contract run on SQLite (Sqlite*Test) and PostgreSQL (Postgres*IT,
  Testcontainers postgres:18-alpine, Docker needed for mvn verify).
- database.properties beside stfu.db, password from STFU_DATABASE_PASSWORD
  or a password file, German start-failure messages (bundle
  i18n/persistence), sample docker-compose.yml, CI job running mvn verify.
Last run: mvn clean verify green: 571 unit tests, 71 ITs, none skipped.
Note: commit 8323a84 on the branch broke the architecture rule
noSecretsInToString (fixed in 852d853); full mvn test now runs per cycle.
docker-compose.yml checked with "docker compose config" only, not started.
Next by plan order: D3 Export and settings.
