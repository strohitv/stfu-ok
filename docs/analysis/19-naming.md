# 19 Naming: every "stfu" of the new app (RN1, 2026-12-31)

The project is stfu-ok, and plain "stfu" means the old C# app. The list below has every name of the new app that says
"stfu" but not "stfu-ok", with where it is and the proposed new name. It was found with grep over the modules, the
poms, `.github/workflows/`, `scripts/`, `packaging/` and the README, leaving out `legacy-*`, `docs/archive/` and
`docs/spec/`. Names in **bold** wait for an open question (Q398-Q402). Everything else is a proposal that the owner
sees at RN1's Gate.

Already stfu-ok (unchanged):
- the root artifactId `stfu-ok`;
- the package `ink.stroh.stfuok`;
- the release JARs (`stfu-ok.jar`, `stfu-ok-mock.jar`, the playlist service's JARs, the Windows test JARs);
- the Updater's assets (`stfu-ok-<version>-<os>-<arch>.<ext>`) and its user agent `stfu-ok-updater`;
- the app data folder `stfu-ok` (DEC Q72) with `logs/stfu-ok.log`, `instance.lock` and `instance.sock`;
- the mock's folder `stfu-ok-mock`;
- the tray ID and tooltip `stfu-ok`, the D-Bus notification app name `stfu-ok`, the `.desktop` file `stfu-ok.desktop`;
- the OS secure storage service `stfu-ok`, Google's application name `stfu-ok`;
- the PostgreSQL defaults `stfu_ok` and `stfu_ok_playlistservice`;
- every name of the playlist service's program, modules, service files and texts (DEC Q298), apart from its
  `stfu.playlistservice.*` keys and `STFU_PLAYLISTSERVICE_*` variables (below).

## 1. Modules (RN2)
These are the 25 module folders and artifactIds `stfu-*`. Each becomes `stfu-ok-*` with the rest of its name kept:

| Today | New |
|---|---|
| stfu-core, stfu-testkit, stfu-app | stfu-ok-core, stfu-ok-testkit, stfu-ok-app |
| stfu-jdbc-support, stfu-os-folders, stfu-os-secrets, stfu-oauth-loopback | stfu-ok-jdbc-support, stfu-ok-os-folders, stfu-ok-os-secrets, stfu-ok-oauth-loopback |
| stfu-desktop-instance, stfu-desktop-notifications, stfu-desktop-tray, stfu-ui-keys | stfu-ok-desktop-instance, stfu-ok-desktop-notifications, stfu-ok-desktop-tray, stfu-ok-ui-keys |
| stfu-script-api | stfu-ok-script-api |
| stfu-adapter-{persistence, export, playlistservice, image, filesystem, script, legacy-csharp, credentials, youtube, desktop, system, updater, ui} (13) | stfu-ok-adapter-{same} |

The module names are also written in these places, which RN2 changes too:
- the root pom's `<modules>` and dependencyManagement, every module's `<artifactId>`, `<name>` and dependencies;
- `.github/workflows/ci.yml` (the `-pl` lists of the Windows steps, lines 51-77) and `csharp-host.yml` (line 31);
- `scripts/windows-test-jars.sh` (`stfu-app/target/release/...`);
- code that names a module's folder:
  - `ResourceReleaseNotes.kt:39` `InstalledNotesPages.FOLDER = "stfu-app/src/main/resources/release-notes/"` (the
    GitHub link of the notes, AC7) and its test `GitHubReleaseSourceIT.kt:151`;
  - `I18nQualityTest.kt:24-25` (`stfu-core`, `stfu-adapter-ui/...`);
  - `ReleaseJarIT.kt:32` (`stfu-testkit`);
- the README (118 places) and 35 files in docs/ (analysis, test lists, PLAN). The docs that record what happened
  (DECISIONS, QUESTIONS, done test lists, archive) keep the old names as history.
- KDoc comments that name a module (`ArchitectureRules.kt`, the architecture fixtures, `StfuOkMockApplication.kt`,
  `MockTitles.kt`, `LoopbackReceiver.kt` and others).

The released files are unchanged: the app JAR is copied to `stfu-ok.jar` already (`stfu-app/pom.xml:188`). Only the
intermediate `target/stfu-app-<version>-exec.jar` becomes `stfu-ok-app-<version>-exec.jar`. No release has been
published, so no GitHub link of older notes points at the old path.

## 2. Config keys `stfu.*` (RN3, **Q398**)
These are set in `application.yaml`, on the command line (`--stfu....`) and in `database.properties` (DEC Q75), and
the README documents them:
- the app:
  - `stfu.ui.enabled`, `stfu.version`, `stfu.scripts.timeout`;
  - `stfu.database.vendor`, `stfu.database.file`, `stfu.database.postgresql.{host, port, name, user, password-file}`;
  - `stfu.google.{client-file, connect-timeout, read-timeout}`, `stfu.youtube.chunk-size`;
  - `stfu.updater.repository`, `stfu.taskbar.desktop-file`;
- the playlist service:
  - `stfu.playlistservice.{folder, managed, log-level, setup-question, google.client-file}`;
  - `stfu.playlistservice.server.{port, reachable-from-other-computers}`;
  - `stfu.playlistservice.tls.{certificate, private-key, keystore}`;
  - `stfu.playlistservice.database.{vendor, postgresql.host, postgresql.port, postgresql.user}`;
- the control program: `stfu.control.{folder, hidden, ui.enabled}`;
- tests only: `stfu.real-api.video` (`RealYouTubeTest`).

The keys also appear in texts, which follow the keys: `persistence.properties` / `_en` lines 2-4 name
`stfu.database.vendor`, `stfu.database.postgresql.port` and `stfu.database.postgresql.password-file`.

## 3. Environment variables `STFU_*` (RN3, **Q398**)
- `STFU_DATABASE_FILE` (`InstanceFolder.kt:11`, `MockData.kt:22`; read before Spring starts);
- `STFU_DATABASE_PASSWORD` (`PostgresPassword.kt:14`);
- `STFU_GOOGLE_CLIENT_ID` and `STFU_GOOGLE_CLIENT_SECRET`, read by the app, the playlist service and its mock
  (`GoogleClientSource.kt:58`, `ServiceClientSource.kt:54`, `MockServiceData.kt:15`) and set in
  `packaging/playlistservice/docker/compose.yaml:14-15`;
- `STFU_PLAYLISTSERVICE_DATABASE_PASSWORD` (`ServicePostgresPassword.kt:12`);
- `STFU_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD` (`ServiceSettings.kt:25`);
- `STFU_DATABASE_VENDOR`, `STFU_PLAYLISTSERVICE_FOLDER`, `STFU_PLAYLISTSERVICE_SERVER_PORT` and
  `STFU_PLAYLISTSERVICE_SETUP_QUESTION`, only through Spring's relaxed binding of the keys of section 2 (README,
  service files in `packaging/`).

## 4. Files and folders (RN3, **Q399**)
- **`stfu.db`**, the database file in `stfu-ok/` (`DatabaseLocation.kt:13`, DEC Q72): proposed `stfu-ok.db`.
- **`backups/stfu-<UTC time>-v<schema>.db`** (`BackupBeforeMigration.kt:17`, prefix `stfu`, DEC Q72): proposed
  `stfu-ok-<UTC time>-v<schema>.db`. The playlist service's prefix is `playlistservice` already.
- **`stfu-mock.db`**, the mock's database in `stfu-ok-mock/` (`MockData.kt:16`): proposed `stfu-ok-mock.db`.
- **`STFUCRD1`**, the first 8 bytes of `credentials.enc` (`FileCipher.kt:16`, DEC Q90). Its key derivation already
  says `stfu-ok credentials v1`. Proposed: keep it. It is a format mark, never shown, and a new one would make every
  existing `credentials.enc` unreadable.
- `ui/stfu.css`, the app's style sheet in its resources (`FxmlViews.kt:37`, `SettingsController.kt:185`): proposed
  `ui/stfu-ok.css`. Users never see it.

## 5. Texts the user sees (RN3, **Q400**)
- `releaseNotes.window.title` "Neue Funktionen des STFU" / "New features of STFU" (`messages*.properties` 637/638,
  the old W12's title): proposed "Neue Funktionen von STFU-OK" / "New features of STFU-OK".
- `signIn.page.title` "STFU – Google-Anmeldung" / "STFU – Google sign-in" and `signIn.page.received` "... zu STFU
  zurückkehren" / "... return to STFU" (`youtube*.properties` 1-3, the page in the browser after the Google sign-in):
  proposed "STFU-OK", as the playlist service's page has it ("STFU-OK Playlistservice – ...").
- The app is "STFU-OK" in `main.close.question` and "stfu-ok" in `templates.header.jars` (line 325). Both stay, as
  Q400 decides.

## 6. Internal names (RN3, follow Q398)
These are seen only in logs, thread dumps and the code:
- thread names `stfu-core`, `stfu-watch`, `stfu-view`, `stfu-updater`, `stfu-scripts`, `stfu-scheduler`, `stfu-exit`,
  `stfu-folders`, `stfu-browser`, `stfu-instance`, `stfu-end-action`, `stfu-playlistservice`,
  `stfu-playlistservice-sign-in`, `stfu-playlistservice-stop`, `stfu-control-timer`, and the pool names
  `stfu-sqlite` and `stfu-postgresql`. Proposed `stfu-ok-*`; `ProductionStartupIT.kt:39` and
  `HeadlessStartupIT.kt:546` check `stfu-core`.
- JavaFX node property keys `stfu.a11y.{prepared, popupWatched, inputWatched, followsTooltip, error}` and
  `stfu.reflow` (stfu-ui-keys): proposed with the prefix of Q398.

## 7. What keeps "stfu" (the old app)
- `legacy-csharp/` and `legacy-playlistservice/`, and every reference to them in the docs.
- The old installation's files that Legacy C# Support reads: `STFU.AutoUploader.exe` and
  `lib/STFU.Lib.Youtube.Automation.dll` (`messages*.properties` 749-751). Their test doubles stay too:
  `stfu.autouploader.EXE` (`FolderLegacyCSharpRuntimeTest.kt:45`) and the old folders `C:\Tools\stfu` and `D:\stfu alt`
  (`LegacyCSharpSettingsRepositoryContract.kt:22-27`).
- The old app's files that phases TI and MG will read (the files below the old installation's `settings` folder),
  with whatever names TI1 finds.
- Texts that mean the old app: "der alten STFU-Installation" / "of the old STFU installation" (`legacyCSharp.*`,
  `settings.legacyCSharp.*`, `messages*.properties` 743-761).
- Old window and screen names in comments and docs ("old W12", `STFU.Lib...`).
- Test values that are plain examples (`my-stfu.desktop` in `SystemTaskbarProgressIT.kt:41`, `me/stfu` in
  `GitHubReleaseSourceIT.kt:151`). These may stay; RN3 may change them along the way.

## 8. Open points
- Q398 the key prefix and the variables;
- Q399 the file names (DEC Q72 says `stfu.db`);
- Q400 the texts;
- Q401 the owner's own data from earlier runs;
- Q402 the file number 19, which MG1 also plans for its own file.
