# Progress
Last session: 2026-12-09, step D1 SQLite and Flyway blocked [!], after C18.
Waiting for answers to Q67-Q72 in docs/QUESTIONS.md:
- Q67 data access technology (JdbcClient, jOOQ, Spring Data JDBC, JPA).
- Q68 storing points in time.
- Q69 CHECK constraints for enum columns.
- Q70 account table and AccountRepository now.
- Q71 transactions over several repositories.
- Q72 database folder, file name and backups.
After the answers: record them in DECISIONS.md, set D1 back to [ ], then
show the test list (Gate: test list). PostgreSQL is D2, the JSON export
and settings storage are D3.
Branch step/d1-sqlite-flyway holds only the question commit (merged).
Last run: mvn clean verify green: 489 unit tests (470 testkit, 19 app), 16 ITs.
