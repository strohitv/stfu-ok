# RN3 The names users see: test list (DEC "Answers to the RN1 questions", owner 2026-12-31; OK 2027-01-01)

Today (docs/analysis/19-naming.md, sections 2-6): the config keys are `stfu.*`, the environment variables `STFU_*`,
the database `stfu.db` with backups `stfu-<time>-v<n>.db`, the mock's `stfu-mock.db`, the credential file's mark
`STFUCRD1`, the style sheet `ui/stfu.css`. Three texts call the app "STFU", five write "stfu-ok". The thread names
are `stfu-*`. The modules are `stfu-ok-*` since RN2.

## Proposals
- P1 Keys (Q398 b): every `stfu.` key becomes `stfuok.`, the rest of its name kept. This covers:
  - the keys of the app, the playlist service, the control program and the mocks (19-naming section 2);
  - their `application.yaml` files and the `@Value`/settings classes;
  - the arguments read before Spring starts: `--stfuok.database.file=` (`InstanceFolder`) and
    `--stfuok.control.folder=` (`ControlFolder`);
  - the arguments the programs pass to each other: the service is started with
    `--stfuok.playlistservice.folder=`, `--stfuok.playlistservice.managed` and
    `--stfuok.playlistservice.google.client-file=` (`ServiceStarter`, `ServiceCommand`), and the control program's
    autostart entry passes `--stfuok.control.hidden`;
  - the service definitions of the setup and the ready files in `packaging/playlistservice/`;
  - the test-only `stfuok.real-api.video`.

  Old `stfu.` keys are no longer read: no fallback, no warning (Q401).
- P2 Variables (Q398 b): `STFUOK_DATABASE_FILE`, `STFUOK_DATABASE_PASSWORD`, `STFUOK_GOOGLE_CLIENT_ID`,
  `STFUOK_GOOGLE_CLIENT_SECRET`, `STFUOK_PLAYLISTSERVICE_DATABASE_PASSWORD`,
  `STFUOK_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD`; the ones Spring derives from the keys follow P1
  (`STFUOK_DATABASE_VENDOR`, `STFUOK_PLAYLISTSERVICE_SERVER_PORT`, ...). `packaging/playlistservice/docker/compose.yaml`
  passes the new Google variables.
- P3 Files (Q399 b):
  - `<app data>/stfu-ok/stfu-ok.db`;
  - backups `backups/stfu-ok-<UTC time>-v<schema version>.db`; only these count for the newest 10;
  - the mock's `stfu-ok-mock/stfu-ok-mock.db`;
  - the style sheet `ui/stfu-ok.css` (a refactoring: every view test loads it).
- P4 Credential file (Q399 b): `credentials.enc` starts with the new mark `STFUOKC1` (8 ASCII bytes, the length of
  `STFUCRD1`). A file with the old mark is a file that cannot be read, as today (DEC Q90). It is renamed to
  `credentials.enc.unreadable-<UTC time>`, logged, and the user signs in again.
- P5 Texts (Q400 a and the owner's rule):
  - "Neue Funktionen von STFU-OK" / "New features of STFU-OK";
  - "STFU-OK – Google-Anmeldung" / "STFU-OK – Google sign-in";
  - "... zu STFU-OK zurückkehren" / "... return to STFU-OK";
  - "STFU-OK" in `templates.header.jars`, `database.startFailed.action` and `jobError.PLAYLIST_SERVICE_NOT_SET_UP`;
  - the database errors name `stfuok.database.*`.

  File, folder, JAR and program names inside texts stay lowercase (`stfu-ok-playlistservice.jar`).
- P6 Names shown by the desktop say "STFU-OK": the tray icon's tooltip (AWT tray and the SNI tray's title) and the
  notifications' app name (D-Bus `app_name`, the AWT tray notifier). Identifiers stay lowercase, because the user
  only meets them as names of folders, files or entries:
  - the SNI tray's id;
  - the OS secure storage's service `stfu-ok` (a new name would lose the stored sign-ins);
  - the app data folder, the `.desktop` file;
  - Google's application name, the Updater's user agent;
  - the playlist service's labels and service names (DEC Q298).

  The texts are yours to review.
- P7 Internal names: the thread and pool names become `stfu-ok-*` (`stfu-ok-core`, `stfu-ok-watch`, ...) and the
  JavaFX node keys `stfuok.a11y.*` and `stfuok.reflow`. Only `stfu-ok-core` has tests; the rest is a refactoring.
- P8 Docs: the README, the user guide and the accessibility guide name the new keys, variables and files. For your
  own data: nothing in the app, no script and no note (Q401). After the merge I ask, then rename on this computer:
  - `stfu.db` and its backups;
  - the mock's database;
  - the keys of a `database.properties`.

  `credentials.enc` is moved aside, and you sign in again.

## Tests
Database, stfu-ok-adapter-persistence and stfu-ok-app:
1. The default SQLite file is `<app data>/stfu-ok/stfu-ok.db` (`DatabaseLocation`).
2. `stfuok.database.file` names the SQLite file. `stfuok.database.vendor` and `stfuok.database.postgresql.{host,
   port, name, user, password-file}` choose and set up PostgreSQL. These are the existing settings tests with the new
   keys.
3. A `database.properties` beside the database with `stfuok.` keys is read (DEC Q75).
4. `--stfuok.database.file=` and `STFUOK_DATABASE_FILE` choose the data folder before Spring starts
   (`InstanceFolder`); `STFUOK_DATABASE_FILE` does so in the mock too (`MockData`).
5. `STFUOK_DATABASE_PASSWORD` gives the PostgreSQL password (`PostgresPassword`).
6. A backup before a migration is `stfu-ok-<UTC time>-v<n>.db`; only `stfu-ok-` files count for the newest 10
   (`BackupBeforeMigration`).

Google, stfu-ok-adapter-youtube, stfu-ok-app, the playlist service and its mock:
7. `STFUOK_GOOGLE_CLIENT_ID` and `STFUOK_GOOGLE_CLIENT_SECRET` give the app's client; `stfuok.google.client-file`
   names the client JSON; `stfuok.google.connect-timeout` and `stfuok.google.read-timeout` are used
   (`GoogleClientSource`, `GoogleConfiguration`).
8. The playlist service and its mock read the same two variables (`ServiceClientSource`, `MockServiceData`).

Playlist service and control program:
9. The service's `stfuok.playlistservice.*` keys are bound (`ServiceSettings`: folder, server port, reachable from
   other computers, TLS, database, log level, setup question, managed).
10. `STFUOK_PLAYLISTSERVICE_DATABASE_PASSWORD` and `STFUOK_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD` give the passwords.
11. The service is started with `--stfuok.playlistservice.folder=` and, if set,
    `--stfuok.playlistservice.google.client-file=` (`ServiceStarter`); a set-up service with
    `--stfuok.playlistservice.managed` (`ServiceCommand`).
12. The setup's service definitions and the ready files in `packaging/playlistservice/` pass
    `--stfuok.playlistservice.*` (`Definitions`, `ReadyFilesTest`).
13. The control program reads `--stfuok.control.folder=` before Spring starts and `stfuok.control.hidden` and
    `stfuok.control.ui.enabled`; its autostart entry passes `--stfuok.control.hidden` (`ControlFolder`, `Autostart`,
    `ControlConfiguration`).

Other keys, stfu-ok-app and the mocks:
14. `stfuok.ui.enabled`, `stfuok.version`, `stfuok.scripts.timeout`, `stfuok.youtube.chunk-size`,
    `stfuok.updater.repository` and `stfuok.taskbar.desktop-file` are used. These are the startup and wiring tests
    with the new keys.

Credentials, stfu-ok-adapter-credentials:
15. A newly written `credentials.enc` starts with `STFUOKC1` and reads back.
16. A file that starts with `STFUCRD1` is handled as unreadable: renamed aside and logged, and the store starts
    empty.

Mock, stfu-ok-mock:
17. The mock's database is `stfu-ok-mock/stfu-ok-mock.db`.

Texts and desktop names:
18. `I18nQualityTest`: no text of either program writes "stfu-ok" in lowercase, except inside a file, folder, JAR or
    program name.
19. `I18nQualityTest`: "STFU" without "-OK" appears only in texts about the old app ("alten STFU-Installation" /
    "old STFU installation", `STFU.AutoUploader.exe`, `STFU.Lib.Youtube.Automation.dll`).
20. The tray's tooltip and the SNI tray's title are "STFU-OK"; its id stays `stfu-ok` (fake tray, fake bus).
21. A notification's app name is "STFU-OK" (D-Bus fake, tray notifier fake).
22. The core's thread is `stfu-ok-core` (`ProductionStartupIT`, `HeadlessStartupIT`).

Kept green: every other test, with `stfu.` keys in test properties changed to `stfuok.`. Also kept green: the
architecture tests, `I18nQualityTest`, `ViewsInPseudoLocaleTest`, `PalettesTest`. Without a test (a refactoring):
- `ui/stfu-ok.css`;
- the JavaFX node keys;
- the other thread names;
- `stfuok.real-api.video`;
- comments.

No test checks that old keys are ignored (Q401: nothing for old names).

## Notes from the implementation (2027-01-01)
- Test 20: the main tray's tooltip and the SNI tray's title are the window title ("Strohis Toolset For Uploads - On
  Kotlin") already; `"stfu-ok"` in `DesktopConfiguration` is only the SNI id, which stays. The lowercase name the
  desktop showed was the tooltip of the notifications' own tray icon (`TrayDesktopNotifications.TOOLTIP`, Windows and
  macOS): now "STFU-OK" (`TrayDesktopNotificationsTest`, `SystemDesktopNotificationsTest`).
- `stfu-view` (19-naming section 6) is not a thread but the style class of every view's root; it became
  `stfu-ok-view` with the style sheet `ui/stfu-ok.css`.
- The keys of the app (tests 2-5, 7, 14) changed in one step: the YAML files nest them all under one top-level key.
- Tests that quote a changed text follow it: `NotificationMailWriterTest`, `ReleaseNotesDialogsTest`,
  `ReleaseNotesModelTest`, `DBusNotificationsIT`.
