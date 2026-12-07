## Data storage
Replace the JSON files with a real database. The user can choose between two
databases, with the embedded one as the default.

- Embedded default: SQLite (single file, persistent). Use the sqlite-jdbc
  driver. Enable WAL mode and foreign key enforcement, and configure the
  connection pool for SQLite's single-writer behavior (for example, a small
  pool and a busy timeout).
- Alternative: PostgreSQL, typically run by the user through Docker. The app
  must NOT start Docker itself. It only needs connection settings (host, port,
  database, user, password), clear error messages when the connection fails,
  and a sample docker-compose.yml shipped with the project. Do not store the
  password in plain text if a reasonable alternative exists, and explain your
  choice.
- Database selection: the user chooses the database in a small configuration
  file (and optionally in a first-run UI). The choice is read at startup, and
  changing it requires a restart. Do not try to switch databases live.
- Migrations: use Flyway (community edition) with versioned SQL migrations.
  - Keep one migration folder per database vendor (for example
    db/migration/sqlite and db/migration/postgresql), selected automatically
    through Spring Boot's Flyway vendor location support. Both folders must
    produce an equivalent logical schema.
  - Keep the schema deliberately portable: simple types, no vendor-specific
    features, no stored procedures. Document any unavoidable differences.
  - Never edit a migration after it has been applied. Add a new one instead.
- Persistence layer: the core defines repository ports. A persistence adapter
  implements them. Propose and justify a data access technology that works
  well with both databases (for example Spring Data JDBC, jOOQ or JPA) and
  explain how it avoids dialect problems. Domain classes must not carry
  persistence annotations.
- Account scoping: repositories for account-owned data take the account
  identifier explicitly and filter by it. Provide no query that returns
  another account's data by accident.
- Upload resume state: the queue entries store the resume information
  described in the YouTube API access section (opaque resume handle,
  confirmed bytes, file fingerprint, timestamps). It is written in
  transactions so it survives a crash, and it is excluded from the JSON
  export.
- Secrets: OAuth tokens and other credentials are not stored in the database.
  They go through the credential store port described in the YouTube
  accounts section.
- File location: the SQLite database file must live in the user's application
  data directory, never next to the executable and never in a temp folder
  (for example %APPDATA% on Windows, ~/.local/share on Linux and
  ~/Library/Application Support on macOS). Make the paths configurable.
- Persistence checks: at startup, verify that a file-based database is in
  use. Add a test proving that data survives an application restart, to catch
  an accidental fallback to an in-memory database.
- Data safety: create an automatic backup of the SQLite file before every
  schema migration. Also provide an export of all user data to a
  human-readable JSON file as a fallback. Wrap related changes in
  transactions.
- Tests: run the same repository and migration tests against both SQLite
  (using a temporary file) and PostgreSQL (using Testcontainers). Also test
  migrating an empty database to the latest version on both.
- Open point: propose (but do not implement yet) how a user could move their
  data from the embedded database to PostgreSQL, and how existing data from
  the old JSON files could be imported (into the single default account).

