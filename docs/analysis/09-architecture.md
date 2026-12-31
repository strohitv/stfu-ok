# 09 Architecture proposal (step A9)

Inputs: docs/spec (04, 05, 06, 07, 08, 09, 10, 11, 12, 14, 16), analyses 00-08,
docs/DECISIONS.md, decided items in docs/SPEC-CHANGES.md. This is a
PROPOSAL. Items that need the owner are in docs/QUESTIONS.md (Q2 onwards);
nothing below pre-empts them. Library versions are not pinned here: B1 pins
and records them after checking current releases (spec/04, spec/05).

## 1. .NET to JVM mapping

### 1.1 NuGet packages

| Old package (A1 section 4) | Used for | JVM replacement (proposal) | Notes / status |
|---|---|---|---|
| Microsoft.CodeAnalysis.CSharp.Scripting 1.3.2 (+ facades) | user scripts | Kotlin scripting host API: `kotlin-scripting-common`, `-jvm`, `-jvm-host` with a custom script definition (spec/04, DEC QL1) | fixed by spec; artifacts are published with every Kotlin release; a spike (labelled, not committed) checks hosting, compile caching and class loading of extra JARs in the jlink runtime |
| FCTB (FastColoredTextBox) | script editor | RichTextFX `CodeArea` with a small Kotlin highlighter of our own | ADD 1 says ask before adding: Q12 lists the options (RichTextFX, the incubating JavaFX `jfx.incubator.richtext` CodeArea, a WebView editor) |
| log4net | logging | SLF4J + Logback (Spring Boot default), configured per run mode (file or stderr, spec/10 rule 7), with a masking layer for secrets | no new dependency beyond Spring Boot |
| Newtonsoft.Json | persistence, API DTOs | not needed for persistence (database). Jackson (Spring-managed, Kotlin module) only for the JSON export/import in its adapter. The Google libraries use their own JSON factory (`GsonFactory`) inside the Google adapter | keep two JSON stacks apart: Gson only behind the Google adapter |
| Microsoft-WindowsAPICodePack | taskbar progress | `java.awt.Taskbar` (window-level progress on Windows, dock progress on macOS) | JDK-8300037 (dock progress missing in jpackage apps) is still open: verify in the packaged macOS build; Linux via the Unity LauncherAPI D-Bus signal, see Q13 |
| ImageProcessor (+ WebP plugin) | scale thumbnails for display and mail (SC2: upload unchanged) | JavaFX `Image` with background loading and requested size for the UI; `javax.imageio` for the mail image; WebP needs an ImageIO plugin (for example TwelveMonkeys) only if WebP thumbnails must be shown | image library decision belongs to step E6 (ADD 5); listed in Q12 |
| MimeKit + BouncyCastle | build the MIME mail | Jakarta Mail API (`MimeMessage.writeTo`, Eclipse Angus implementation) inside the Gmail adapter, or a small hand-built MIME writer | ask before adding (Q12); BouncyCastle not needed |
| Google.Apis.Drive.v3 (+ Auth, JWT, IdentityModel) | Updater source | none until the release source is chosen (Q10) | |
| CoreTweet, OAuth | Twitter | dropped (DEC QL6) | |
| (none, hand-written HTTP) | YouTube, OAuth, Gmail | `google-api-services-youtube` (v3, date-based revision), `google-api-services-gmail` (v1), `google-api-client`, `google-oauth-client` (+ `-java6`/`-jetty` receiver), `google-http-client` with `NetHttpTransport` | spec/05; transitive versions checked against Spring Boot's managed versions with the Maven enforcer `dependencyConvergence` rule (B1) |

### 1.2 Framework and OS APIs

| Old API | Use | JVM replacement |
|---|---|---|
| Windows Forms | all windows | Swing `JFrame` host + JavaFX content in `JFXPanel`, FXML views and `fx:root` components (spec/04, 02-ui.md) |
| `FileSystemWatcher` | live events | outbound port `DirectoryChangeSource`; adapters: JDK `WatchService` (native on Windows (ReadDirectoryChangesW) and Linux (inotify, one watch per directory, so recursion is managed by the adapter)); on macOS the JDK `WatchService` polls (the FSEvents implementation JDK-8293067 was never confirmed as integrated), so macOS needs either a library (for example `io.methvin:directory-watcher`, JNA + FSEvents) or our own FFM binding; plus a polling adapter and a per-directory selector (spec/07). Choice: Q9 |
| `HttpListener` on port 10801 | OAuth redirect | the library's loopback receiver on a free port (`LocalServerReceiver`; check whether the current version uses Jetty or the JDK `com.sun.net.httpserver`; spec/09 forbids web-server dependencies for the app, the OAuth receiver is a special case to confirm, Q4) |
| `NotifyIcon.ShowBalloonTip` | desktop notification | port `DesktopNotifier`; adapters: `java.awt.SystemTray`/`TrayIcon.displayMessage` where supported (Windows, many Linux desktops), Linux `org.freedesktop.Notifications` over D-Bus as an alternative, macOS to verify (TrayIcon messages are limited there); no-op fallback |
| `Process.Start(url)`, `explorer.exe logs` | links, log folder | `java.awt.Desktop.browse/open` in the desktop adapter (UI-local, 02-ui.md U2, U46, U47) |
| `shutdown.exe -s -t 60` | end action | port `SystemPower` with OS adapters: Windows `shutdown /s /t 60` (abort `shutdown /a`), Linux `systemctl poweroff` or `shutdown -h +1` (abort `shutdown -c`; may need polkit), macOS AppleScript via `osascript` (asks for automation permission); the delay and a cancel command live in the core (ADD 8). Verify each without admin rights in E-steps |
| `Process.GetProcesses`, `Exited` | wait for programs | port `ProcessWatcher` on `java.lang.ProcessHandle.allProcesses()` and `onExit()`; filter to the current user; selection by PID as in the old app (Q14 asks about names) |
| `fusion.dll` GAC lookup | extra assemblies | not needed: extra JARs are file paths (DEC QL2) |
| `System.IO.Compression` | Updater zip | `java.util.zip` (if the release format stays a zip, Q10) |
| `BackgroundWorker`, `Timer`, `Thread.Sleep` | background work | injected `Clock`, scheduler and executor ports in the core (spec/14); JavaFX `Platform.runLater` only in the UI adapter |
| `System.Web` `HttpUtility`, `MimeMapping` | escaping, MIME types | a small escaping helper in the mail adapter; MIME type by extension from a table in the YouTube adapter (`Files.probeContentType` is OS-dependent) |
| `./settings/*.json` | data | SQLite (default) or PostgreSQL through Flyway (spec/11, 08 section 1.2) |
| plain-text tokens | credentials | port `CredentialStore`; adapters: OS keyring (Windows Credential Manager, macOS Keychain, Linux Secret Service) and an encrypted-file fallback (Q11) |

### 1.3 JDK 25 notes

- The Security Manager is permanently disabled (JDK 24, JEP 486): there is no
  in-process sandbox for scripts on this JDK. Script isolation options are in
  section 8 and Q7.
- Native access (JNA, FFM, sqlite-jdbc) needs `--enable-native-access` for the
  modules or the class path (B1 lists the flags, CLAUDE.md B1 item).
- jlink: the runtime must include `jdk.localedata` (spec/12), `java.desktop`
  (Swing, Taskbar), `jdk.httpserver` if the OAuth receiver uses it,
  `java.sql`, `jdk.crypto.ec` / `java.net.http` as the Google libraries need,
  and the JavaFX modules; the Kotlin scripting host needs the compiler on the
  class path at runtime (size impact, measured in the spike).

## 2. Hexagonal structure

### 2.1 Core (domain and application, no framework)

Package root `ink.stroh.stfuok`:
- `core.domain`: Account, Template (+ PublishTime, PlannedVideo,
  NotificationSettings), WatchPath, UploadJob (+ steps, resume state value),
  ArchiveEntry, Playlist, Category, Language, value types (AccountId,
  TemplateId, JobId, FilePathKey, Version for optimistic locking), the
  PublishScheduler, the closest-path TemplateSelector, the placeholder
  parser (expression structure only, no script engine), the quota wait rule,
  the retry policy, readiness/stability rules.
- `core.application`: use cases implementing the inbound ports; the upload
  pipeline runner; the AutoUploader routine (scan, rescan, polling decisions
  delivered by the source, readiness, duplicates, selection, script call,
  queueing); notification decisions; taskbar progress service; end-action
  service; the permission check (one place, spec/09 rule 9); the
  single-account policy component (spec/06 rule 6); the instance guard
  (spec/10 rule 11).
- `core.port.inbound`: interfaces from 02-ui.md section 3 (AccountPort,
  UploadQueuePort, ManualUploadPort, AutoUploaderPort, RunControlPort,
  TemplatePort, ScriptPort (separate permission, spec/09 rule 10), PathPort,
  ArchivePort, PlaylistPort, CatalogPort, ReleaseNotesPort, UpdatePort,
  AppPort, SnapshotPort for late subscribers), plus their request/result
  transfer types and stable error codes in categories (spec/10 rule 5).
- `core.port.outbound`: YouTubeUploadPort, YouTubeAuthorizationPort,
  YouTubeCatalogPort (channel, playlists, categories, languages),
  MailPort, CredentialStore, repositories (per aggregate, account-scoped),
  ScriptRuntime, DirectoryChangeSource, FileSystemProbe (size, mtime,
  writable, list), TaskbarProgress, DesktopNotifier, SystemPower,
  ProcessWatcher, ReleaseSource, UpdateInstaller, PlaylistScheduleService
  (design only), EventPublisher, Clock, Scheduler, Random, InstanceLock,
  TransactionRunner.

The core depends only on the Kotlin standard library. Concurrency inside the
core uses the injected Scheduler/Executor ports, not coroutines, so tests
stay deterministic without extra libraries (revisit if a use case needs
structured concurrency).

### 2.2 Events (spec/09 rule 3, spec/10 rule 9)

EventPublisher fan-out to several subscribers; events are immutable data
(type, ids, timestamp, payload, per-entity sequence number); a SnapshotPort
returns the current state with the last sequence numbers; progress events go
through a throttling decorator per subscriber (at most N per second, last
value wins). The desktop UI subscribes through an adapter that hops to the
JavaFX thread. Resume handles, tokens and secrets are never part of an
event (spec/09 rule 10).

### 2.3 Adapters

| Adapter | Implements | Main dependency |
|---|---|---|
| desktop UI | inbound (controllers call inbound ports), outbound EventPublisher subscriber | JavaFX, Swing, Spring controller factory |
| Google | YouTubeUploadPort, YouTubeAuthorizationPort, YouTubeCatalogPort, MailPort (Gmail) | Google API client libraries (types never leave the module) |
| persistence | repositories, TransactionRunner, InstanceLock | JDBC, Flyway, sqlite-jdbc, PostgreSQL driver, data-access library (section 2.5) |
| scripting | ScriptRuntime | Kotlin scripting host |
| file watching | DirectoryChangeSource (native per OS + polling + selector), FileSystemProbe | JDK, macOS choice per Q9 |
| desktop integration | TaskbarProgress, DesktopNotifier, SystemPower, ProcessWatcher | java.desktop, D-Bus/FFM per Q13 |
| credentials | CredentialStore | OS keyring library or FFM, encrypted file (Q11) |
| updater | ReleaseSource, UpdateInstaller | per Q10 |
| export/import | JSON export of user data, import of the old JSON files | Jackson |
| test kit | in-memory/fake implementations of every outbound port, contract test bases, the headless test client (spec/09 rule 14) | none |

### 2.4 Maven modules

Parent `stfu-ok` (packaging pom, the existing generated coordinates
ink.stroh:stfu-ok kept for the parent) with modules:

| Module | Contains | May depend on |
|---|---|---|
| `stfu-ok-core` | domain, application, ports | Kotlin stdlib only |
| `stfu-ok-testkit` | fakes, contract test bases, headless test client | core, JUnit (test scope for users) |
| `stfu-ok-adapter-persistence` | repositories, migrations (`db/migration/sqlite`, `db/migration/postgresql`) | core, JDBC libs |
| `stfu-adapter-google` | YouTube, OAuth, Gmail | core, Google libs |
| `stfu-adapter-scripting` | script runtime | core, Kotlin scripting |
| `stfu-adapter-filewatch` | directory monitoring | core (+ macOS library) |
| `stfu-ok-adapter-desktop` | taskbar, notifications, power, processes, credentials (split later if it grows) | core, java.desktop |
| `stfu-ui-desktop` | FXML views, controllers, view models, components | core (ports only), JavaFX, Spring (controller factory) |
| `stfu-ok-app` | Spring Boot application: wiring of all beans, run mode, configuration, main entry, packaging | everything above |
| later `stfu-adapter-cli`, `stfu-adapter-web`, `stfu-ok-adapter-updater` | new inbound/outbound adapters | core |

Why modules (spec/09 rule 13): the compiler enforces that the core cannot
see adapters or frameworks; a CLI or web adapter is a new module that the
desktop build can leave out; the Google libraries' transitive dependencies
stay out of the core's class path. ArchUnit still checks the finer rules
inside modules (controllers only use ports, no static account holder, ...).
Spring is used only in `stfu-ok-app` (configuration classes, `@Bean`
definitions) and for the FXML controller factory in `stfu-ui-desktop`;
adapters are plain Kotlin classes, so they stay testable without a context.
B1 starts with `stfu-ok-core`, `stfu-ok-testkit` and `stfu-ok-app`; the other modules
are created by the slices that need them (no empty modules).

### 2.5 Data access (spec/11)

Proposal: Spring's `JdbcClient` with hand-written, portable SQL in the
persistence adapter, row mapping in the adapter, one Flyway folder per
vendor. Reasons: the schema is small (08 section 1.2), the SQL is kept to a
portable subset and runs in the same repository tests against SQLite and
PostgreSQL, no dialect layer to fight (Spring Data JDBC has no built-in
SQLite dialect; JPA's SQLite support depends on a community dialect).
Alternative: jOOQ open-source edition (supports both SQLite and PostgreSQL;
type-safe queries, but code generation at build time needs a schema
source). Not a blocking question; B-step for persistence confirms.

SQLite: WAL, `foreign_keys=ON`, busy timeout, pool size 1 for writes,
short transactions; database file in the app data directory (configurable);
backup copy before each migration; a startup check that the URL is a file.

## 3. Run modes and startup

- `RunMode` (core value): DESKTOP now; later CLI_AUTOMATED, CLI_INTERACTIVE,
  BACKGROUND, and TEST for the headless test.
- `main(args)` in `stfu-ok-app` passes all arguments to Spring
  (`SpringApplication.run` with `WebApplicationType.NONE`) and to a
  `RunModeResolver` (pure, unit-tested). Desktop is the default.
- Inbound adapters are beans activated by run mode
  (`@ConditionalOnProperty("stfu.run-mode")` or a profile per mode). Only the
  desktop starter bean (an `ApplicationRunner`) touches Swing/JavaFX; it
  creates the Swing frame on the EDT and the JFXPanel scene on the FX
  thread. The context itself never needs a display (headless startup test,
  B5).
- The old `showreleasenotes` argument: the Updater's hand-off ("show release
  notes after an update") is kept as an argument or a flag file, per Q10.
- Logging is configured per run mode (spec/10 rule 7).
- Shutdown hook: stop the AutoUploader routine, ask the pipeline to pause
  uploads at the next safe point, persist resume state (already written per
  chunk), release the instance lock (spec/10 rule 4).

## 4. StandardUploader

DEC Q1: no StandardUploader window, mode or launcher. Manual upload is the
add-videos dialog (ManualUploadPort, 02-ui.md U11-U14) and the queue
(UploadQueuePort). Nothing else to place.

## 5. Host-machine interactions (spec/09 rule 12, spec/10 rule 12)

| Interaction | Desktop | Remote or CLI later |
|---|---|---|
| OAuth sign-in | loopback flow, opens the system browser | needs a browser on the host: options in Q4 (device flow if its scopes allow upload and gmail.send (verify), copy-a-URL-and-paste-the-redirect, sign in on the host only) |
| file and folder choosers | native/JavaFX dialogs (UI-local) | paths typed as text; remote browsing restricted (Q6) |
| taskbar, notifications | OS adapters | no-op adapters (or terminal progress) by run mode |
| end action "shut down" | SystemPower adapter | same port; a CLI run can request it, permission level "control queue" |
| open link / log folder | `java.awt.Desktop` | not offered |

## 6. Cross-cutting rules (summary of the decisions this proposal builds on)

- Errors: use cases return result types with stable codes and categories
  (success, invalid input, not found, needs attention, authorization
  required, quota, temporary failure, internal error) and message keys with
  parameters (spec/09, spec/10, spec/12).
- Optimistic versioning on templates, watch paths and jobs; idempotent
  "queue file" (same file key gives the existing job).
- Caller context and permission levels (read-only, control queue, change
  configuration, edit scripts) checked in one place; the desktop UI has all.
- Secrets: a `Secret` value type whose `toString()` is masked; ports and
  transfer types never carry tokens, client secrets, passwords or resume
  handles; a log appender test proves known secrets never reach the log
  (B3 item).
- Instance guard: one row-level lock in the database (plus a file lock for
  SQLite) owned by the process that runs the AutoUploader or the upload
  routine; a second process gets "already running" (spec/10 rule 11). Q8
  asks whether a CLI controls a running instance instead.
- Time: instants in UTC in storage, wall-clock times with an explicit zone
  where the user means local time (publish slots, next upload suggestion,
  quota reset in America/Los_Angeles).

## 7. Updater (ADD 10, input for Q10)

Old behavior to keep (A7 section 2, SC14 decision (a)): check at every
start, ask, never during uploads, backup, settings kept, release notes after
an update. Per-OS install options:
- Portable zip / jlink app-image (all OS): download the new image next to
  the old one, verify, then a small helper (the same app started in an
  "install" run mode from a temporary copy) swaps directories after the main
  process exits, keeps the old one as backup, rolls back on failure.
- Native installers from jpackage (MSI/EXE, DMG/PKG, DEB/RPM): download the
  installer, verify, launch it and exit; the OS installer does the upgrade
  (MSI upgrade codes; macOS replaces the bundle; Linux packages need the
  package manager and usually root, so "notify and link" may be the honest
  option there).
Verification options: SHA-256 checksums published over HTTPS, plus a
detached signature (for example minisign or GPG) checked with a public key
built into the app. Release source options: GitHub Releases (public API, no
key), an own HTTPS server with a JSON manifest, the old Google Drive folder
(needs an API key, which must not be committed). Decided in Q10.

## 8. Script sandboxing (spec/04, ADD 1)

Scripts are user code with the app's rights (as in the old app, which could
read accounts.json). With the Security Manager gone, options:
1. Trusted code, in process: document clearly, never pass credentials,
   keep tokens out of files the script can read (OS keyring), run with a
   timeout on a separate thread (cooperative: a runaway loop can only be
   abandoned, not killed).
2. Separate process per evaluation batch: a small script-runner JVM
   (jlink'ed) with a reduced environment, killed on timeout; costs start-up
   time and memory; OS-level restrictions (sandbox-exec, seccomp, job
   objects) per OS would be extra work.
3. Restricted script definition: only whitelisted imports and helper
   functions in the script definition; this limits normal use but cannot
   stop reflection.
Recommendation to discuss: 1 for v1 (behavior of the old app), with
timeouts and the keyring keeping secrets out of reach, and 2 as the path if
remote script editing is ever added. Q7.

## 9. Test strategy

- Pyramid: unit tests in `stfu-ok-core` (ms, no I/O, fakes, injected clock and
  scheduler), contract tests for every port with two implementations (fake
  and real) in `stfu-ok-testkit`, integration tests per adapter (SQLite temp
  file and PostgreSQL via Testcontainers; real temp directories per OS;
  local stub HTTP server or the library's mock transport for Google;
  JFXPanel/TestFX for views), very few end-to-end checks. Surefire for unit
  tests, Failsafe for `*IT` integration tests (B4).
- Characterization tests from the analyses, marked as ported behavior, with
  deliberate differences flagged: closest-path selection and ties (05 2.1,
  SC6), duplicate rules (05 2.3), ignore rules (05 2.4, SC7), move
  collision numbering (05 2.5), placeholder parsing and evaluation order
  (06 1.2-1.4, SC9 (a)), constants and helper functions incl. FindNumber
  (06 1.3, 1.7, SC10 (c) as difference), scheduling examples A-M (06 2.3,
  SC12 for the loop), suggestion advance (SC11 (a)), quota wait rule
  (04 3.2, new zone rule as difference), retry constants (04 3.1, SC3), job
  state transitions (04 1.3), notification rules (07 1.2, SC15), end-action
  conditions (05 3.1), taskbar progress (05 4, new states as difference).
- Two fake accounts in core and persistence tests (spec/16).
- Headless test client in `stfu-ok-testkit` driving the main use cases through
  the inbound ports and following events (spec/09 rule 14); display-less
  startup test (B5).
- ArchUnit rules (B3) introduced one per cycle, each with a red test first
  against a deliberately violating fixture.
- No mocking framework planned; if one is needed later, justify it.

## 10. Risks

| Risk | Mitigation |
|---|---|
| Kotlin scripting host size, start-up time and class loading in jlink | early spike; compile cache; measure |
| macOS: no native WatchService in the JDK, dock progress under jpackage (JDK-8300037), notifications, shutdown permissions | adapter per OS with fallback; manual checklist on packaged builds |
| Resuming a stored session URI is not documented for the Java client | own status query and continuation on the library transport inside the adapter (spec/05); spike |
| Google OAuth verification of the sensitive scopes (`youtube`, `gmail.send`); testing-mode refresh tokens (reportedly 7 days) | owner action in the Google console; clear re-sign-in flow |
| Quota: uploads have their own daily bucket and changing unit costs | no fixed cost in code; quota errors handled per account/project |
| SQLite with several processes (desktop + CLI) | WAL, busy timeout, short transactions, instance guard |
| JFXPanel inside Swing (threading, HiDPI, macOS) | early spike in the UI slice; strict thread hopping in one adapter |
| Updater on installed builds (permissions, signed bundles) | decide packaging and update approach together (Q10) |
| Script sandbox impossible in-process on JDK 25 | section 8, Q7 |
| Porting user templates: old C# scripts do not run in Kotlin | import keeps the text, marks templates, helps the user (Q15) |
| Scope: the old app has many small behaviors; analyses list them, SC decisions settle them | test lists per slice derived from the analyses |

## 11. First draft test lists for B2 and B3

Plain behaviors, not code. Each step still gets its "Gate: test list"
review; these drafts are the starting point.

### 11.1 B2 Walking skeleton

Trivial use case: register a watch directory and list it (PathPort with an
in-memory WatchPathRepository). It touches an inbound port, a use case, an
outbound port, a fake adapter and the account scoping, without any real I/O.

Acceptance (double loop, outer test first):
1. `addedWatchDirectoryAppearsInTheListOfItsAccount`: through PathPort, add a
   directory for account A with the default template; listing account A
   returns exactly that entry with the default options of the old app
   (filter "*.mp4;*.mkv", not recursive, not hidden, active, search order
   name ascending, no move; 05 section 1.5).

Unit tests driving it:
2. `listIsEmptyForAnAccountWithoutDirectories`.
3. `directoriesOfAnotherAccountAreNotListed` (two fake accounts, spec/16).
4. `addingTheSameDirectoryTwiceForOneAccountIsRejectedWithErrorCode`
   (old rule: unique full path; result type with a stable code, no
   exception text).
5. `addReturnsTheNewEntryWithVersionOne` (optimistic versioning from the
   start).
6. `listKeepsInsertionOrder` (the order is the tie-breaker of the template
   selection).
7. Contract test for WatchPathRepository, run against the in-memory fake
   (the real adapter joins in the persistence slice).

Run mode and entry point:
8. `resolvesDesktopModeWhenNoArgumentsAreGiven`.
9. `resolvesDesktopModeAndKeepsUnknownArguments` (all arguments are passed
   through, nothing is dropped; the old `showreleasenotes` is preserved for
   later use).
10. `mainForwardsAllArgumentsToTheApplication` (main delegates to a
    testable launcher function; no Spring context needed for this test).
11. `applicationContextStartsInTestModeWithoutStartingTheDesktopUi`
    (integration test in `stfu-ok-app`: Spring context in non-web mode, the
    desktop starter bean is absent in test mode; full headless check is
    B5).
12. Build checks (no production logic): the generated `contextLoads` test is
    moved to integration tests (B1 item) and still passes.

### 11.2 B3 Architecture tests

One rule per cycle. Each rule first runs RED against a deliberately
violating fixture class in a test-only package, then the rule is scoped to
the production packages and runs GREEN. Fixtures stay in the test sources so
the rule keeps proving it can fail.

1. `coreDependsOnNoFramework`: classes in `..core..` must not depend on
   `org.springframework..`, `javafx..`, `java.awt..`, `javax.swing..`,
   `java.sql..`, `javax.sql..`, `com.google.api..`, `com.google.auth..`,
   JDBC drivers, `java.nio.file.WatchService`, keyring or console libraries
   (stdlib and `java.time` allowed).
2. `portsUseNoUiTypes`: `..core.port..` must not depend on JavaFX, AWT or
   Swing (spec/09 rule 14).
3. `controllersDependOnlyOnInboundPortsAndViewModels`: classes in
   `..ui..controller..` may use `..core.port.inbound..`, their view models,
   JavaFX and the i18n helper, nothing from `..core.domain..`,
   `..core.application..`, outbound ports or other adapters.
4. `noConsoleAccessInCoreOrPorts`: no use of `System.out`, `System.err`,
   `System.in`, `java.io.Console`, or terminal libraries in `..core..`
   (field access and method calls checked).
5. `youtubeLibraryTypesOnlyInTheGoogleAdapter`: `com.google.api.services..`,
   `com.google.api.client..` used only in `..adapter.google..`.
6. `noStaticHolderOfTheCurrentAccount`: no static (or Kotlin `object`/
   companion) field whose type is Account, AccountId or a credential type;
   no class named like `CurrentAccount*` with static state.
7. `noSecretsInLogs`: (a) ArchUnit: types carrying secrets use the `Secret`
   value type (fields named like token, password, secret, resumeHandle
   in transfer types and events are forbidden unless typed `Secret`);
   (b) a log-capture test: run a fake flow with known secret values
   through the application and assert none of them appears in any log
   line. (Part (b) may move to the first slice that handles secrets if
   B3 has no flow yet; then B3 keeps only (a) and the toString masking.)
8. `transferTypesAndEventsCarryNoDomainEntities` (spec/09 rule 5):
   inbound port signatures use only transfer types, ids, enums,
   `java.time` and Kotlin stdlib types.
9. `adaptersDoNotDependOnEachOther`: an adapter package/module only depends
   on the core (and the testkit in tests).
Rules 1-7 are named in the PLAN; 8 and 9 are proposed additions (from
spec/09) to confirm at the B3 test-list gate.
