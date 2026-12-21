# PS3 Service persistence: test list (DEC Q290, Q291, Q296, Q311, X9; owner: not yet accepted)

The service's own database (SQLite default, PostgreSQL optional, Flyway per vendor) behind the
ChannelRepository and TaskRepository ports, and the TokenStore (OS credential store where the
running account reaches it, else an owner-only token file). The contracts of PS2 (testkit) run
against every real implementation. The service app itself (wiring into a running program) is PS5.

## Proposals in this list (accepting the list accepts them)
- P1 Two new adapter modules, mirroring stfu-ok: stfu-ok-playlistservice-persistence (package
  ink.stroh.stfuok.playlistservice.adapter.persistence) and stfu-ok-playlistservice-credentials
  (package ...playlistservice.adapter.credentials). Neither depends on stfu-core, nor on
  stfu-adapter-persistence or stfu-adapter-credentials: those bring stfu-ok's database.properties
  loader, start failure texts and the stfu-core ports. A new architecture rule checks that no
  playlistservice class uses ink.stroh.stfuok.core or ink.stroh.stfuok.adapter.
- P2 Shared JDBC code instead of copies (Q292 "shared where it fits"): (a) the helpers that use no
  stfu-core type move from stfu-adapter-persistence into a new module stfu-jdbc-support (package
  ink.stroh.stfuok.jdbc): Database (JdbcClient and transactions), SqliteDataSource (pool name as a
  parameter), PostgresDataSource and ConnectionFailure (they report the kind of problem; the texts
  stay in each program), BackupBeforeMigration (file name prefix as a parameter), PersistenceCheck
  and the OS application data directory of DatabaseLocation. Pure refactorings, stfu-ok's tests move
  with the code and stay green. (b) own small copies in the service module. Recommendation: (a).
- P3 Shared OS secret storage: (a) the OS backends (Windows Credential Manager and macOS Keychain
  through java-keyring, the own Secret Service client on dbus-java) move behind a plain interface
  "SecretEntries" (load, save, delete a secret by entry name under a service name; probe at
  opening) into a new module stfu-os-secrets without stfu-core; stfu-adapter-credentials keeps its
  CredentialStore classes on top of it (refactoring, behavior and its ITs unchanged). (b) the
  service module depends on stfu-adapter-credentials and with it on stfu-core (types only).
  Recommendation: (a).
- P4 Instance folder (Q298, Q311): "stfu-ok-playlistservice" in the running user's application
  data directory (the rules of Q72: %APPDATA%, $XDG_DATA_HOME or ~/.local/share, ~/Library/
  Application Support), overridden by the property stfu.playlistservice.folder. A system service
  run as the user who set it up finds the same folder. Database file "playlistservice.db". Note
  for PS9: a custom $XDG_DATA_HOME is not seen by a system service, so the setup writes the folder
  into the service definition.
- P5 Database choice like Q75: "database.properties" in the instance folder, keys
  stfu.playlistservice.database.vendor = sqlite | postgresql (default sqlite), .postgresql.host
  (localhost), .port (5432), .name (stfu_ok_playlistservice), .user (stfu_ok_playlistservice),
  .password-file; the same keys work as command-line or environment overrides. The password comes
  from the environment variable STFU_PLAYLISTSERVICE_DATABASE_PASSWORD or the password file; no
  credential store entry (Q92's third source needs a window that writes it; the service has none).
  A failed PostgreSQL connection ends the start (no fallback to SQLite, Q76) with one English log
  message naming host, port, database, user and the kind of problem, never the password.
  The service logs in English (no German texts on a server); texts the window shows come in PS7a.
- P6 Schema V1, the same on both vendors (Q67-Q69): table channel (id, title,
  youtube_channel_id unique, needs_sign_in) and table task (id, channel_id referencing channel
  without cascade, video_id, playlist_id, due_at, state, attempts, version, changed_at,
  video_title, playlist_title, last_error_code, last_error_detail, not_public_since,
  temporary_failures, failing_since; index on channel_id). Instants as epoch milliseconds,
  enums as TEXT read by name (an unknown value is rejected when reading). Ids are never reused
  (SQLite AUTOINCREMENT, PostgreSQL identity), so a token entry of an unlinked channel can never
  belong to a new channel. Lists are ordered by id (the contracts' "order added").
- P7 Before migrating a non-empty SQLite file a VACUUM INTO copy goes to backups/ in the instance
  folder as playlistservice-<UTC time>-v<schema version>.db; the newest 10 are kept (Q72). No
  backup for PostgreSQL (Q76).
- P8 Token store choice (Q291, Q311): the OS store of the running account is probed once at start
  (connect and search, no write, like Q91). If it opens it is used, else the token file; the
  choice is logged once at INFO with the reason (on a headless server the file is the normal case,
  so not WARNING). With the OS store active, a token found only in the file moves into it; delete
  removes from both. A token only in an OS store this run cannot reach (user service switched to
  a system service) is not found: the channel needs a new sign-in (PS4 reports it). Moving tokens
  during the service setup is a question for PS9. OS entries: service "stfu-ok-playlistservice",
  entry "channel/<id>".
- P9 Token file "tokens.properties" in the instance folder, not encrypted (Q291 (a): protected by
  file permissions, documented in the README): owner-only from creation (POSIX 600; on Windows an
  ACL with only the owner and no inherited entries); a file found with wider permissions is
  narrowed and logged at WARNING; written atomically (owner-only temporary file in the same
  folder, then a move); a file that cannot be read is renamed to tokens.properties.unreadable-<UTC
  time>, logged at WARNING, and the store starts empty (like Q90). No message or exception ever
  contains a credential.
- P10 No import of the old Derby data (Q296); the README says so (old tokens belong to the old
  OAuth client, channels are linked again).
- P11 Each module offers a Spring @Configuration (plain, no auto-configuration) with its beans
  (ChannelRepository, TaskRepository / TokenStore); PS5 imports them into the service app.

## Refactorings (P2, P3; one commit each, all tests green before and after)
- [ ] R1 New module stfu-jdbc-support; the helpers of P2 move there; stfu-adapter-persistence uses
      them; their tests move along.
- [ ] R2 New module stfu-os-secrets with SecretEntries; the OS backends move there;
      stfu-adapter-credentials uses them; its unit tests and OsCredentialStoreIT stay green.

## Modules and architecture
- [ ] 1 Both service modules build in the reactor; the architecture rules cover them (P1: no
      stfu-core, no stfu-ok adapter; no secrets in toString).

## Location and settings (P4, P5)
- [ ] 2 Default instance folder per OS (Windows with and without APPDATA, macOS, Linux with and
      without XDG_DATA_HOME); stfu.playlistservice.folder overrides it; the database file lies in it.
- [ ] 3 Settings from the keys: defaults, vendor in any case, blank counts as missing; an unknown
      vendor or an invalid port refuses the start naming the value.
- [ ] 4 database.properties in the instance folder is read when present; command-line and
      environment values win over it; it is never required.
- [ ] 5 Password: environment variable first, then the password file, else none; an unreadable
      password file refuses the start naming the file.

## SQLite
- [ ] 6 A new file migrates to V1 with both tables; foreign keys are enforced; the data source is
      a file, never in memory (PersistenceCheck).
- [ ] 7 Backup before a migration of a non-empty file with the playlistservice- prefix, newest 10
      kept, none for an empty file (test-only migration V1000 as in stfu-ok).
- [ ] 8 SqliteChannelRepositoryTest runs ChannelRepositoryContract.
- [ ] 9 SqliteTaskRepositoryTest runs TaskRepositoryContract.
- [ ] 10 Adapter rules: ids are never reused after a delete (channel and task); a second channel
      with the same YouTube channel id is refused; a task of an unknown channel is refused; a
      stored unknown state or error code is rejected when reading; null and non-null error are
      both kept.
- [ ] 11 Channels and tasks survive closing and opening the file again.

## PostgreSQL (ITs, Testcontainers postgres:18-alpine, Q73)
- [ ] 12 Migration IT: V1 on an empty database, the same tables as SQLite.
- [ ] 13 PostgresChannelRepositoryIT and PostgresTaskRepositoryIT run the contracts and test 10.
- [ ] 14 A failed connection ends the start with the kind of problem (unreachable, sign-in
      refused, database missing) and never logs the password.

## Token store (P8, P9)
- [ ] 15 TokenFileStoreTest runs TokenStoreContract.
- [ ] 16 The file is owner-only (POSIX 600 on Linux and macOS; on Windows owner-only ACL, CI only);
      wider permissions are narrowed with a warning; no temporary file is left after a write.
- [ ] 17 A store opened again reads the saved tokens; an unreadable file is set aside and the store
      starts empty; no exception text or log line contains a credential.
- [ ] 18 The choosing store (fakes): OS store opens -> used, file-only token moved on load, delete
      from both; OS store fails -> file, the reason logged once at INFO; the probe writes nothing.
- [ ] 19 OsTokenStoreIT runs TokenStoreContract against the real OS store under service
      "stfu-ok-playlistservice-test" and removes its entries (Linux in the verify job; Windows and
      macOS CI only, not seen locally).

## Wiring and docs
- [ ] 20 The two @Configuration classes give working beans in a small context with SQLite in a
      temporary instance folder (token file when the OS store fake fails).
- [ ] 21 CI: the token store IT also runs in the Windows and macOS jobs (like the credential store
      ITs).
- [ ] 22 README: the service's instance folder, database.properties keys, password sources, token
      storage and the owner-only file (Q291), the system service note (Q311), no import of the old
      data (Q296).
