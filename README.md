# STFU-OK

Kotlin rewrite of "Strohis Toolset Für Uploads", a desktop YouTube uploader
with a template engine for user scripts and an AutoUploader that watches
directories. The old C#/.NET source is kept locally as a read-only reference
(`legacy-csharp/`, not in git), and so is the old Java playlist service
(`legacy-playlistservice/`, not in git), which phase PS of
[docs/PLAN.md](docs/PLAN.md) rebuilds as "STFU-OK Playlistservice": a headless
service for any machine that adds videos to playlists once they are public.

## Accessibility (Barrierefreiheit)

Both programs work with the keyboard only (F1 lists every key), with screen readers on Windows (Narrator, NVDA) and
macOS (VoiceOver), with large text up to 200 % system scaling, and with "Darstellung" (light, dark, high contrast;
Windows' own high contrast is followed by itself). Linux has no screen reader support, and status changes are not
announced. [docs/accessibility-guide.md](docs/accessibility-guide.md) says how to use each of these and lists every
limit. The developer notes are in the section "Accessibility (phase AC)" below.

Status: walking skeleton, architecture tests and CI (steps B2 to B4 of
[docs/PLAN.md](docs/PLAN.md)): one trivial use case (register and list watch
directories) through an inbound port with an in-memory outbound adapter, the
run mode concept, and ArchUnit rules that enforce the dependency rules.

## Requirements

- JDK 25 (LTS). Check with `mvn -v`: it must report Java version 25.
- Maven, installed on the machine (no Maven wrapper). Tested with 3.10.2.
- For `mvn verify`: Docker (tested with 29.9), because the PostgreSQL
  integration tests start `postgres:18-alpine` through Testcontainers
  (DEC Q73). They are never skipped; without Docker they fail.

## Build and test

| Command | Runs |
|---|---|
| `mvn test` | unit tests (Surefire) |
| `mvn verify` | unit tests and integration tests (`*IT`, Failsafe), including PostgreSQL through Testcontainers |

Unit tests are classes whose name ends in `Test` or `Tests`; they are fast
and use no real I/O. Integration tests are classes whose name ends in `IT`
(for example the Spring context start). Every module gets both plugins from
the root `pom.xml`, so a new adapter module only has to follow the naming.

## Continuous integration

`.github/workflows/ci.yml` runs `mvn test` (unit tests) on Windows, Linux
and macOS with Temurin JDK 25 and the Maven installed on the runner image
(no Maven wrapper). The file system and directory monitoring integration
tests (real temporary directories) run there too, through `mvn verify` of
`stfu-ok-testkit` and `stfu-ok-adapter-filesystem` (E9); the packaging builds
join the matrix in the steps that add them (spec/13). A second
job runs `mvn verify` on Linux, where the runner has Docker, so the
integration tests, the PostgreSQL ones included, run there too (DEC Q73).
That job runs inside `dbus-run-session` with an unlocked gnome-keyring, so
the credential store's integration tests use a real Secret Service; the
Windows and macOS jobs also run `mvn verify` for `stfu-ok-adapter-credentials`
against the Credential Manager and the login keychain (DEC Q93).

## Versions (checked on JDK 25 in step B1)

In use by the build:

| Component | Version |
|---|---|
| JDK | 25 (tested with OpenJDK 25.0.5.1) |
| Kotlin | 2.5.0 (latest stable on 2026-12-08) |
| Spring Boot | 4.2.0 (manages JUnit Jupiter 6.1.3, Flyway 12.11.0, PostgreSQL driver 42.7.14, Jackson 3) |
| Maven | tested with 3.10.2 |

Planned libraries, loaded and exercised on JDK 25 with Kotlin 2.5.0 in a
throw-away spike (not committed). Each slice pins the version it adds and
re-checks for newer releases then.

| Library | Version | Result on JDK 25 |
|---|---|---|
| JavaFX (controls, fxml, swing) | 27.0.1.1, pinned in the root `pom.xml` (DEC Q132, newest stable on 2026-12-13; needs JDK 25) | FXML loaded; every window is a JavaFX Stage (AC2c, DEC Q353 b; until then the main window was a JFXPanel in a Swing JFrame); unit tests on its headless platform, StageHostIT green with a real window on this Linux machine; javafx-swing only for a test |
| RichTextFX | 0.11.7 | CodeArea created on the FX thread |
| commonmark-java | 0.33.0 (AC7, DEC Q397) | the release notes' Markdown parsed in unit tests (`MarkdownNotesTest`) |
| Kotlin scripting (`kotlin-scripting-jvm`, `kotlin-scripting-compiler-embeddable`, `kotlin-compiler-embeddable`) | 2.5.0, the project's Kotlin version | E1: K2 REPL sessions, first compile about 1.2-1.6 s, then 50-150 ms |
| sqlite-jdbc | 3.54.1.0 | WAL and foreign keys enabled on a file database |
| Flyway (Boot-managed) | 12.11.0 | migration applied on SQLite |
| PostgreSQL driver (Boot-managed) | 42.7.14 | driver loads (no server in the spike); D2: contracts green on PostgreSQL 18 |
| Testcontainers (`testcontainers-postgresql`) | 2.0.5, pinned in the root `pom.xml` (DEC Q73) | D2: `postgres:18-alpine` started on Docker 29.9 |
| `flyway-database-postgresql` (Boot-managed) | 12.11.0 | D2: migration applied on PostgreSQL 18 |
| google-api-services-youtube | v3-rev20261204-2.9.3, pinned in the root `pom.xml` | client and videos.insert request built (no network); E3: channels.list on the mock transport; E4a: resumable videos.insert on the mock transport; E4b: videos.list and videos.update on the mock transport; E5: own resumable protocol (status query, continuation) on the mock transport |
| google-api-services-gmail | v1-rev20261201-2.9.3, pinned in the root `pom.xml` (E7, latest on 2026-12-12; its client version matches google-api-client) | E7: users.messages.send on the mock transport |
| google-api-client | 2.9.3, pinned | E3: desktop sign-in with PKCE on the mock transport |
| google-http-client (BOM) | 2.2.1, pinned | E3 |
| google-oauth-client (BOM; `-java6` for the receiver interface) | 1.39.0 (last release 2025-05), pinned | E3: no longer brings Jetty; its `LocalServerReceiver` is not used (DEC Q101) |
| guava, error_prone_annotations | 33.4.8-jre, 2.36.0, pinned (convergence, see "Google sign-in") | E3 |
| io.methvin:directory-watcher | 0.19.1 | event received on Linux (uses the JDK watcher there; FSEvents path only on macOS); E10: not used, an own FSEvents binding through FFM instead (DEC F1) |
| dbus-java (core, native-unixsocket transport) | 5.2.2, pinned in the root `pom.xml` (DEC Q88) | connected to the session bus; E2: the own Secret Service client works on KDE's ksecretd; E8: desktop notifications (org.freedesktop.Notifications) and the embedded daemon of the D-Bus IT |
| Angus Mail (Jakarta Mail, Boot-managed) | 2.0.5 | MIME message with UTF-8 subject written; E7: multipart/related with an inline PNG, read back in tests |
| TwelveMonkeys imageio-webp | 3.15.3, pinned in the root `pom.xml` (E6b, still the latest release on 2026-12-11) | WebP reader registered; E6b: reads the WebP test image |
| ArchUnit | 1.5.1 | classes imported |
| TestFX | 4.0.18 | F1: not used; the unit tests use the headless platform of JavaFX 27 instead |
| java-keyring | 1.0.4, pinned, without its Linux backend (DEC Q88) | E2: last release 2023-08; its Linux backend (secret-service 1.8.1) works only on dbus-java 4 and gave the B1 failure "No available keyring backend found" on dbus-java 5, so it is excluded; used for Windows and macOS only (checked in CI, not on this machine) |

Also observed: `java.awt.Taskbar` is not supported on this Linux desktop
(as expected, DEC Q13 plans a D-Bus adapter); JNA 5.16.0 and jna-platform
5.13.0 arrive together through directory-watcher and java-keyring and must
be aligned when those slices add them (dependency convergence, spec/05).
Since E2 java-keyring brings JNA and jna-platform 5.13.0, aligned.

## JDK 25 warnings and native access

JDK 24+ warns about "restricted methods" (native code, JEP 472) and about
`sun.misc.Unsafe` memory access (JEP 498). Observed in the B1 spike, run
once with `--illegal-native-access=deny` to find every caller:

| Caller | What it does | Needs |
|---|---|---|
| sqlite-jdbc | `System::load` of its native library | native access |
| JavaFX `javafx-graphics` (prism, glass) | loads its native libraries | native access; F1: the tests of `stfu-ok-adapter-ui` run with `--enable-native-access=ALL-UNNAMED`; the app JAR does not carry the manifest attribute yet (packaging, G) |
| JNA (java-keyring) | native calls | native access; E2: java-keyring loads it only on Windows and macOS, not checked on this Linux machine; to confirm in G5 (E10: directory-watcher is not used) |
| Windows taskbar interface (FFM, `stfu-ok-adapter-desktop`, Windows only, AC2b) | `SymbolLookup.libraryLookup`, downcalls | native access; the module's tests run with `--enable-native-access=ALL-UNNAMED` |
| FSEvents binding (FFM, `stfu-ok-adapter-filesystem`, macOS only) | `SymbolLookup.libraryLookup`, downcalls, one upcall | native access; E10: the module's tests run with `--enable-native-access=ALL-UNNAMED` (no warning); the app JAR does not carry the manifest attribute yet (packaging, G) |
| dbus-java native-unixsocket transport | uses the JDK's UNIX domain sockets | nothing (no warning observed) |
| Kotlin compiler (scripting host) | `sun.misc.Unsafe::invokeCleaner` | warning only; `--sun-misc-unsafe-memory-access=allow` silences it; will break when a future JDK denies it, track the Kotlin release notes |
| Mockito (pulled in by spring-boot-starter-test) | dynamic agent loading | excluded from the build: the project uses hand-written fakes |

Flags:
- Development, tests and `java -jar` (everything on the class path):
  `--enable-native-access=ALL-UNNAMED`. With it, all spike checks passed
  without restricted-method warnings. An executable JAR can carry the same
  setting as the manifest attribute `Enable-Native-Access: ALL-UNNAMED`.
- Packaged builds (jlink/jpackage): the same flag through the launcher's
  Java options if the app stays on the class path; if JavaFX goes on the
  module path, `--enable-native-access=javafx.graphics,ALL-UNNAMED`
  (JavaFX itself warns "Unsupported JavaFX configuration" when loaded from
  the class path). The class path versus module path choice is made in the
  packaging steps (spec/13).
- No flag is set in the build yet, because no module uses native code so
  far; each slice that adds such a library adds the flag to the Surefire
  and Failsafe `argLine` and to the run configuration.

## Modules

| Module | Content |
|---|---|
| `stfu-ok-core` | domain, use cases and ports; depends on no framework |
| `stfu-ok-testkit` | fakes of the outbound ports, contract test bases, headless test client |
| `stfu-ok-playlistservice-core` | playlist service (phase PS): domain, use cases and ports; depends on no framework and not on `stfu-ok-core` (PS2) |
| `stfu-ok-playlistservice-testkit` | playlist service: fakes, contract test bases and the core tests (PS2) |
| `stfu-ok-playlistservice-persistence` | playlist service: channels and tasks on SQLite or PostgreSQL in its own database (PS3) |
| `stfu-ok-playlistservice-credentials` | playlist service: the YouTube tokens in the OS secure storage or an owner-only token file (PS3) |
| `stfu-ok-playlistservice-youtube` | playlist service: the code exchange, token refresh and YouTube calls on Google's client library (PS4) |
| `stfu-ok-playlistservice-app` | STFU-OK Playlistservice: the headless Spring Boot web app with its HTTPS API (PS5) |
| `stfu-ok-playlistservice-window` | the window of the playlist service: one fx:root component that stfu-ok and the control program show; talks to the service only through the client (PS7a) |
| `stfu-ok-oauth-loopback` | the desktop sign-in parts both programs use: the loopback receiver of Google's redirect, PKCE and the consent address (PS7a) |
| `stfu-ok-playlistservice-control` | "STFU-OK Playlistservice", the control program: the window without stfu-ok, the service on this computer or another one, tray, notices of failed tasks, start with the login (PS7c) |
| `stfu-ok-desktop-instance` | one running instance per folder for both desktop programs: lock, "show" channel, hand-over to the window (PS7c R1) |
| `stfu-ok-desktop-notifications` | desktop notifications for both programs: AWT tray (Windows, macOS), D-Bus (Linux), the choice between them (PS7c R2) |
| `stfu-ok-desktop-tray` | the tray icon with its menu and what closing a window does, for both programs: a StatusNotifierItem on Linux where a host shows it, else AWT (BUG1a); the AWT icon also carries the notifications on Windows and macOS (KB4) |
| `stfu-ok-ui-keys` | the keyboard control of the JavaFX windows: keys written in the views, their names, menu entries that press buttons, yes/no questions (KB3) |
| `stfu-ok-os-folders` | the user's application data directory for every program (PS7c R3) |
| `stfu-ok-playlistservice-client` | playlist service: the API types shared by service and clients, the client port and its HTTPS client on java.net.http (PS6) |
| `stfu-ok-jdbc-support` | SQL helpers both programs use: SQLite pool, backup before a migration, PostgreSQL failure kinds (PS3 P2) |
| `stfu-ok-os-secrets` | the OS secure storage both programs use: Credential Manager, Keychain, Secret Service (PS3 P3) |
| `stfu-ok-adapter-persistence` | persistence adapter: the repository and settings ports on SQLite or PostgreSQL with JdbcClient and Flyway |
| `stfu-ok-adapter-export` | export adapter: the JSON export of all user data with Jackson 3 |
| `stfu-ok-adapter-playlistservice` | playlist service adapter: the core's connection to the playlist service ("Verbindung testen") on the PS6 client (PS7b) |
| `stfu-ok-adapter-image` | image adapter: thumbnail previews for the views and mails with ImageIO and TwelveMonkeys (E6b) |
| `stfu-ok-script-api` | what template scripts see: the built-in functions and the constants; depends on nothing else |
| `stfu-ok-adapter-script` | script adapter: the ScriptPort with the Kotlin K2 REPL compiler |
| `stfu-ok-adapter-legacy-csharp` | Legacy C# Support adapter: the requirements of the user's old stfu installation on Windows (CS3), the .NET host and its client (CS4), the host built on the user's machine and one host per video (CS5) |
| `stfu-ok-adapter-credentials` | credential adapter: the credential store port on the OS secure storage, with an encrypted file fallback |
| `stfu-ok-adapter-youtube` | YouTube adapter: Google sign-in and calls with Google's client libraries (E3), the video upload (E4a), the details step and the optional real-API test (E4b), resuming uploads (E5), playlists (E6a), the thumbnail step (E6b), categories and languages (E6c), mail notifications through Gmail (E7) |
| `stfu-ok-adapter-filesystem` | file system adapter: the file system port on java.nio, on which the core scans and polls real directories (E9) |
| `stfu-ok-adapter-desktop` | desktop adapter: desktop notifications from the tray icon (Windows, macOS) and through D-Bus (Linux) (E8) |
| `stfu-ok-adapter-ui` | desktop UI (inbound adapter): the main window as a JavaFX Stage, FXML views, controllers, the UI bundle (F1, AC2c) |
| `stfu-ok-app` | Spring Boot application (non-web): wiring, run modes, main entry |

Adapter and UI modules are added by the steps that need them (see
[docs/analysis/09-architecture.md](docs/analysis/09-architecture.md)
section 2.4).

## Code structure

Root package `ink.stroh.stfuok`.

| Package | Module | Content |
|---|---|---|
| `core.domain` | stfu-ok-core | domain types (for example `Account`, `SingleAccountPolicy`, `Template`, `QueueEntry`, `WatchPath`, ids) |
| `core.application` | stfu-ok-core | use cases implementing the inbound ports (for example `WatchPathService`), `EventBus`, `PermissionEnforcement` |
| `core.port.inbound` | stfu-ok-core | inbound ports and their transfer types (for example `WatchPathPort`, `WatchPathView`, `EventPort`), results, caller context |
| `core.port.outbound` | stfu-ok-core | outbound ports (for example `WatchPathRepository`) |
| `testkit` | stfu-ok-testkit | in-memory fakes and contract test bases (for example `WatchPathRepositoryContract`) |
| `startup` | stfu-ok-app | `Launcher` behind `main`, `RunMode`, `RunModeResolver`, Spring configuration |
| `wiring` | stfu-ok-app | Spring configuration that creates the core's use cases behind their inbound ports (for example `UseCaseConfiguration`) |

Application context tests (`*IT` in stfu-ok-app) import `FakeOutboundAdapters`,
which registers the testkit fakes as the outbound adapters; real adapters
come with their slices. The repositories are the real SQLite ones: the
test-only `config/application.yaml` gives every context a fresh file under
`target/it-db/`, and `FakeOutboundAdapters` seeds the accounts and
templates the tests use. `HeadlessStartupIT` starts the full context with
`java.awt.headless=true` and calls a use case through its inbound port
(spec/10 rule 2). There, `HeadlessTestClient` (testkit), a test-only inbound
adapter without any UI, drives the use cases through the inbound ports
(spec/09 rule 14) and follows the events through the event port.
BUG7: Maven's test runs (Surefire and Failsafe, root pom) set `XDG_DATA_HOME` and `APPDATA` to the module's
`target/test-data-home`, so a test that sets no folder of its own never reaches the real application data folder
(`TestDataHomeTest`, `TestDataHomeIT`; on macOS the folder comes from the home folder, which the tests keep).

Tests: unit and acceptance tests of the use cases live in
`stfu-ok-testkit/src/test` (they need the fakes; core cannot depend on the
testkit without a module cycle). Every implementation of an outbound port
extends the port's contract test base.

## Architecture tests

ArchUnit rules in `stfu-ok-app/src/test/.../architecture` (stfu-ok-app sees the
production classes of every module). `ArchitectureTest` checks the
production classes; `ArchitectureRulesTest` proves each rule against
violating and compliant fixtures in `architecture/fixture`.

| Rule | Enforces |
|---|---|
| core free of frameworks | `core..` uses only itself, `java..`, `kotlin..` (no `kotlin.script..`), `org.jetbrains.annotations..`; no AWT, JDBC or JDK directory watching |
| controllers | classes named `*Controller` (outside core) never use `core.application`, outbound ports or their implementations, persistence classes, or domain classes that no inbound port exposes |
| no UI types in ports and core | no JavaFX, Swing, AWT or RichTextFX types in `core..` |
| no Swing | no class uses `javax.swing..` or `javafx.embed.swing..`: every window is a JavaFX Stage, which screen readers reach (AC2c, DEC Q353 b) |
| no console in ports and core | no `System.in/out/err`, `java.io.Console`, Kotlin console functions or terminal libraries in `core..` |
| Google types | `com.google.api.services..`, `com.google.api.client..` and `com.google.auth..` only in packages named `youtube` |
| no static account holder | no static field that can change and whose name, owner or type mentions "account" |
| keyring libraries | `com.github.javakeyring..` and `pt.davidafsilva.apple..` only in `adapter.credentials` |
| no secrets in `toString` | no `toString` reads a field or getter named like a secret (token, secret, password, passphrase, credential, apikey, accesskey, resumehandle), nor the value of a value class named like one |
| playlist service window stands alone | `playlistservice.window..` uses no stfu-ok package, no part of the service itself (core, app, adapters) and no Spring (PS7a); JavaFX is allowed there only, the headless service packages keep the no-desktop-UI rule |
| control program stands alone | `playlistservice.control..` uses no stfu-ok package and no part of the service itself (core, app, adapters), only the client, the window and the shared modules (PS7c) |
| shared modules stand alone | `instance..`, `notifications..`, `folders..`, `ossecrets..`, `oauth..` and `jdbc..` use neither stfu-ok nor the playlist service (PS7c) |
| playlist service client in its adapters | inside stfu-ok, only `adapter.playlistservice` and `adapter.ui.playlistservice` (and the wiring) use `playlistservice.api..`, `playlistservice.client..` and `playlistservice.window..` (PS7b) |
| playlist service client stands alone | `playlistservice.api..` and `playlistservice.client..` use only themselves, the JDK, Kotlin and Jackson: no part of the service, no Spring (PS6) |

Conventions the rules rely on: UI controllers end in `Controller`; the
YouTube adapter lives in a package named `youtube`. Limits: secrets passed
directly to a log call are not detected; the account rule is a name
heuristic.

## Accounts

An account is one authorized YouTube channel (DEC Q96, replacing Q2):
`Account` with its `AccountId`, which is the channel id; not an application
user. Every further channel needs its own sign-in. Templates belong to exactly one account; a queue
entry takes the account of its template when it is created
(`QueueEntry.forTemplate`) and keeps it. The account is always passed
explicitly (architecture rule: no static holder of the current account).

Single-account restriction: enforced only in `SingleAccountPolicy`
(`core.domain`): the first account may connect, the connected one may
re-authorize, a second one is rejected. To lift it, change `mayConnect`
there; schema, ports and adapters stay multi-account. Tests use the two fake
accounts `TestAccounts.A` and `TestAccounts.B` (testkit).

## Google sign-in

Core: the inbound `AccountPort` (`AccountService`) starts a sign-in
(CHANNEL or MAIL; it returns the address to open in the system browser),
finishes it with a pasted address (DEC Q4), cancels it, signs a channel or
the mail login out, and lists the accounts with "authorized" (a token is
stored, DEC A1) and the mail login's address (READ; all others
CHANGE_CONFIGURATION). The result of a sign-in arrives as an event:
ACCOUNT_SIGNED_IN (the account is saved with title and country, its
playlists are reloaded, DEC Q50; a failed reload is only logged),
MAIL_SIGNED_IN, or SIGN_IN_FAILED with a stable code (ONLY_ONE_ACCOUNT,
SIGN_IN_DENIED, SIGN_IN_CANCELLED, NO_CHANNEL, SIGN_IN_FAILED). A channel
that `SingleAccountPolicy` refuses is not stored. ACCOUNT_SIGNED_OUT and
MAIL_SIGNED_OUT follow a sign-out; the account's data stays. One sign-in
at a time: a new one cancels the pending one (DEC A2). The outbound
`AuthorizationPort` has a fake and a contract test (testkit); the views
come in F.

Adapter (`stfu-ok-adapter-youtube`, `GoogleAuthorization`, DEC Q94-Q101):

- Desktop flow as Google recommends for desktop apps: the system browser,
  a redirect to `http://127.0.0.1:<random port>`, PKCE (S256),
  `access_type=offline`, `prompt=consent` and a random `state`. The
  receiver (`LoopbackReceiver`) implements the library's
  `VerificationCodeReceiver` around the shared receiver of
  `stfu-ok-oauth-loopback` (JDK HTTP server, PS7a R1), because the library's
  `LocalServerReceiver` ignores `state` and cannot take a pasted address
  (DEC Q101). After the code exchange the channel is read with
  `channels.list(mine=true)`; a login without a channel ends as NO_CHANNEL.
- Scopes (DEC Q98, Q100): `.../auth/youtube` for a channel (needed for
  upload, details, thumbnails and playlists); `.../auth/gmail.send`,
  `openid` and `email` for the one global mail login (DEC Q97), whose
  address is read from the ID token of the token answer.
- Tokens: never the library's plain file store. `CredentialDataStore`
  implements the library's `DataStore` on the credential store port: a
  channel's token is the entry `google-oauth` of its account, the mail
  token the global entry `google-mail`, its address `google-mail-address`.
  A token is stored only when the core keeps the sign-in. `withYouTube`,
  `withMail` and `withGmail` (for the upload and the mail adapter) refresh an expired token and
  save it; no token or a refused refresh (`invalid_grant`) is
  "authorization required", a network failure is temporary; API error
  answers (quota, invalid requests) are left to the calling adapter (see
  "YouTube video upload"). `withYouTube` takes an extra request initializer
  that runs after the token and the timeouts, for the upload's retries.
  Sign-out revokes the refresh token at Google and deletes it even if
  revoking fails (logged without the token).
- Timeouts (DEC Q99): every call to Google has a connect timeout of 20 s
  and a read timeout of 60 s (`stfuok.google.connect-timeout`,
  `stfuok.google.read-timeout`, for example `--stfuok.google.read-timeout=2m`);
  the upload uses the same timeouts per request.
- Proxy (DEC Q99): the transport is the JDK's `HttpURLConnection`, which
  follows the JVM's proxy selector. At startup the app sets
  `java.net.useSystemProxies=true` unless it is already set, so the
  operating system's proxy settings apply. A user can instead start the
  app with `-Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port>` (and
  `-Dhttp.nonProxyHosts=...`), or turn the system proxies off with
  `-Djava.net.useSystemProxies=false`. Proxies that need a login are not
  supported in version 1.

Developer setup (DEC Q95). The OAuth client is never in the repository:

1. In the Google Cloud console of the owner's project, enable the "YouTube
   Data API v3" (and the "Gmail API" for mail), configure the consent
   screen (audience "External") and add yourself as a test user.
2. Create an OAuth client of type "Desktop app" and download its JSON.
3. Either set `STFUOK_GOOGLE_CLIENT_ID` and `STFUOK_GOOGLE_CLIENT_SECRET` in the
   environment, or start the app with
   `--stfuok.google.client-file=/path/outside/the/repository/client_secret.json`.
   The variables win over the file. Without both, sign-in reports
   GOOGLE_CLIENT_NOT_CONFIGURED. How releases get the client is decided
   in G.

The client secret of a desktop app is not confidential: anyone can read it
from an installed app, and Google says so. The app therefore treats it like
the client id: kept out of the repository and out of logs (`GoogleClient`
hides it in its text), but not relied on. The sign-in is protected by PKCE,
the random `state` and the loopback redirect instead.

Google's rules (checked 2026-12-10) and their impact for the owner:

- While the project's publishing status is "Testing", only the listed test
  users (at most 100) can sign in, and their refresh tokens expire after 7
  days: channels and the mail login must sign in again every week. Tokens
  issued during Testing keep that limit after publishing; sign in again.
- `youtube` and `gmail.send` are "sensitive" scopes (not "restricted"): a
  published app needs Google's verification (privacy policy, demo video,
  justification of each scope; about 10 days), but no third-party security
  assessment. Until then users see the "unverified app" warning and the app
  is limited to 100 users. `openid` and `email` need no verification.
- Unused refresh tokens can still expire after about six months, and a user
  can revoke access at any time; both end as "authorization required".

Dependencies: the module's Maven Enforcer rules (`dependencyConvergence`,
`requireUpperBoundDeps`) fail the build when Google's libraries and Spring
Boot's managed versions meet in different versions. Result on 2026-12-10:
guava (29.0 to 33.4.8 requested) and error_prone_annotations (2.35.1 and
2.36.0) are not managed by Spring Boot and are pinned to the highest
requested version (guava as `-jre`); gson, commons-codec, httpclient,
commons-logging and grpc-context come in Spring Boot's versions, which are
newer than requested. Updating: the YouTube library's version is
`v3-rev<date>-<client version>`; take the newest revision on Maven Central
whose client version equals `google-api-client.version`, raise both
together (and the http and oauth BOMs to what that client requests), then
run `mvn verify` and resolve what the enforcer reports.

Limits: no test calls the real Google API (the optional one comes with E4b,
DEC A3); tests use the library's mock transport and a real loopback
receiver.

## Credential store

Tokens and passwords never go into the database, the config files or the
repository (spec/06 rule 4). They live behind the outbound port
`CredentialStore` (save, load, delete, delete all of an account): a key is
an account id, or none for a global secret, plus a name such as
`google-oauth`; secrets are opaque text (DEC Q89). Adapter:
`stfu-ok-adapter-credentials`.

Options compared (spec/06 rule 4) and the choice (DEC Q11, Q88):

| Option | For | Against |
|---|---|---|
| OS secure storage through a library (chosen) | the OS protects the secrets per user and unlocks them with the session; users know the tools (Credential Manager, Keychain Access, KWallet, Seahorse) | one dependency per OS family; a Linux desktop may have no Secret Service |
| own FFM bindings for the three OS APIs | no library | much more code to write and keep working; rejected in Q11 |
| encrypted file only | no OS dependency | the key must live on the same machine; weaker |

What is built:
- Windows and macOS: java-keyring (Credential Manager, Keychain). It cannot
  list entries, so an extra entry per account lists the names of its
  secrets for "delete all".
- Linux: an own small Secret Service client on dbus-java 5.2.2 (session
  bus, "plain" session, so the secret crosses only the user's own bus). It
  covers GNOME Keyring, KWallet's ksecretd and KeePassXC. java-keyring's
  Linux backend needs dbus-java 4 and is excluded, so the app keeps one
  dbus-java version (the taskbar adapter uses it too, Q13).
- Entry names: service `stfu-ok`, account `<account id or global>/<name>`.
  On Linux the attributes are `service`, `account` and `owner`, and new
  items go to the default collection.
- Fallback (DEC Q90): `credentials.enc` in the app data folder beside
  `stfu-ok.db`. AES-256-GCM, with the key derived by HKDF-SHA256 (the JDK 25
  KDF API, no dependency) from the machine id plus the OS user name, and a
  random salt in the file. The machine id comes from `/etc/machine-id`
  (else `/var/lib/dbus/machine-id`), Windows `MachineGuid` (`reg query`)
  or macOS `IOPlatformUUID` (`ioreg`). The file is rewritten atomically,
  owner-only (600) where POSIX permissions exist. A file that cannot be
  decrypted (another machine or user, or damaged) is renamed to
  `credentials.enc.unreadable-<UTC time>` and logged; the store starts
  empty, and the user signs in again. The file starts with the mark
  `STFUOKC1` (RN3).
- Choice (DEC Q91): at startup the OS store is opened and searched once (no
  write, no prompt). If that fails, this run uses the file. The reason is
  logged at WARNING, and `CredentialStorePort` reports the status with a
  German notice (`credentials.fileFallback` in the UI bundle `i18n/messages`) for the
  UI (F). Reading looks in the OS store, then in the file; a secret found
  only in the file moves into the OS store. Delete removes from both. A
  failing OS call, for example a dismissed unlock prompt, fails that call
  and never falls back silently. A prompt waits at most 2 minutes.

Why the added complexity and dependencies: the OS stores are the safe
default and need user-level libraries (java-keyring with JNA and jkeychain,
dbus-java). The fallback exists because a Linux session (headless, minimal
window managers) may have no Secret Service, and spec/06 asks for a clean
fallback with a message.

Limits:
- The fallback key is derived from values that any program of the same
  user can read. The file stops casual reading and copying to another
  machine, not code running as the user (scripts can read it, see "What
  scripts can do").
- java-keyring reports a missing entry and a failed read the same way;
  every failed read counts as "not stored".
- dbus-java prints a secret struct with its value in `toString`, so the
  client never logs those structs.
- The Windows and macOS stores are tested only in CI (DEC Q93); on this
  machine the Linux store runs (`OsCredentialStoreIT`, service
  `stfu-ok-test`, which removes its entries).
- Since PS3 the OS stores live in `stfu-ok-os-secrets` (package
  `ink.stroh.stfuok.ossecrets`: a `.gitignore` rule ignores every folder
  named `secrets`); this adapter keeps its `CredentialStore` classes on top
  and turns their failures into `CredentialStoreException`. The playlist
  service's `OsTokenStoreIT` (service `stfu-ok-playlistservice-test`) runs
  in the same CI step.

## Results, events, callers

- Results (`core.port.inbound`): every use case returns `UseCaseResult`
  (`Success` or `Failure`). A failure has a stable `ErrorCode` (the enum
  name is the code) with a `ResultCategory` and a message key; parameters
  travel as `Message(key, parameters)`, translated by each adapter. Codes
  and categories are pinned by `UseCaseResultTest`: never rename them.
- Events: `EventBus` (`core.application`) is the `EventPort` for adapters
  and the `EventPublisher` for use cases. Events are self-contained (type,
  entity id, account, per-entity sequence number, time from the injected
  clock, plain data). `snapshot` returns the latest event of each entity:
  subscribe first, then take the snapshot, and skip events whose sequence
  is not higher. A subscriber may ask for at most one progress event per
  interval and entity. Limits: subscribers run on the publishing thread
  and a throwing subscriber reaches the use case; a progress value dropped
  by throttling is only replaced by a later event.
- Callers: every inbound port method takes a `CallerContext` and is tagged
  with `@RequiresPermission` (`READ`, `CONTROL_QUEUE`,
  `CHANGE_CONFIGURATION`, `EDIT_SCRIPTS`). `PermissionEnforcement.protect`
  (`core.application`) is the one place that checks them; the wiring wraps
  every port with it, and an architecture rule requires the tag and the
  caller context on every method of a `*Port` interface. The local desktop
  caller has every permission.

## Database

- Data access (DEC Q67): Spring's `JdbcClient` with hand-written SQL kept
  to the subset SQLite and PostgreSQL share, and explicit row mappers in
  `stfu-ok-adapter-persistence`. There is no dialect layer to go wrong; the
  same SQL runs in the contract tests on both vendors. Spring
  Data JDBC ships no SQLite dialect and JPA needs a community one; jOOQ
  needs code generation from a database. Domain classes carry no
  annotations; ArchUnit keeps JDBC, Flyway and the drivers inside the
  adapter.
- File: `stfu-ok/stfu-ok.db` in the application data directory
  (`%APPDATA%`, `$XDG_DATA_HOME` or `~/.local/share`,
  `~/Library/Application Support`), overridable with the property
  `stfuok.database.file`. At startup the database must be a file (no
  `:memory:`); `DatabaseRestartIT` proves data survives a restart.
- Connections: WAL, `foreign_keys` on, a busy timeout of 5 s, a pool of 4.
- Migrations: Flyway from `db/migration/{vendor}` (Spring Boot fills in
  `sqlite` or `postgresql`). Never edit an applied migration. Before migrating a
  non-empty database a consistent copy (`VACUUM INTO`) goes to
  `backups/stfu-ok-<UTC time>-v<version>.db` next to it; the newest 10 stay
  (Q72).
- Schema v1 (`V1__schema.sql`, analysis/08 1.2): account (no tokens, Q70),
  template with notification, publish time, planned video and field
  tables, watch_path (unique per account and directory), upload_job with
  tag, notification, done step and resume tables, archive_entry,
  youtube_playlist, youtube_category, youtube_language, app_setting.
  V2 (`V2__upload_options.sql`, E4a): `made_for_kids` on template and
  upload_job (existing rows "no", DEC B3) and the insert options
  `notify_subscribers`, `auto_levels`, `stabilize` on upload_job.
  V3 (`V3__changed_details.sql`, E4b): the table
  `upload_job_changed_detail` (job, field) for the detail fields changed
  since the last details step (SC17). V4
  (`V4__category_language_cache.sql`, E6c): `youtube_category` and
  `youtube_language` recreated (both were never written before) as
  account-scoped caches per UI language with a `position` (DEC Q106);
  only assignable categories are stored, so `assignable` is gone.
  Instants are epoch milliseconds, wall-clock times ISO text (Q68); enums
  are TEXT without CHECK, an unknown value fails reading (Q69). Queue and
  archive keep a lowercase file key, because SQLite's `LOWER()` knows only
  ASCII. The archive allows the same file twice (a duplicate queued
  anyway, Q59). Repositories return times at the stored precision.
- Transactions (Q71): the outbound `TransactionPort.inTransaction`; moving
  a finished job into the archive and back run in one transaction; nested
  calls join. An entry and its resume data are written together.
- Not yet: repositories for the category and language caches (their
  tables exist).
- Choosing the database (DEC Q75): `database.properties` beside
  `stfu-ok.db` (the folder of `stfuok.database.file`), read once at startup; a
  change needs a restart. Keys: `stfuok.database.vendor` = `sqlite`
  (default) or `postgresql`, `stfuok.database.postgresql.host` (localhost),
  `.port` (5432), `.name` (stfu_ok), `.user` (stfu_ok), `.password-file`.
  The same keys on the command line (`--stfuok.database.vendor=...`) or in
  the environment (`STFUOK_DATABASE_VENDOR`, ...) win over the file.
- Log file (DEC Q112, E7): `logs/stfu-ok.log` beside `stfu-ok.db` (the
  folder of `stfuok.database.file`, else the stfu-ok app data folder), set
  by the `LogFile` post-processor before logging starts; Spring Boot's
  Logback rolls it (its defaults: 10 MB per file, 7 days kept). A
  `logging.file.name` or `logging.file.path` given at startup wins. The
  failed mail names this folder.
- PostgreSQL password (DEC Q74): never in `database.properties`. It comes
  from the environment variable `STFUOK_DATABASE_PASSWORD`, else from the
  password file (its whole content without the final line break, like a
  Docker secret), else there is none (a server that trusts local
  connections). The variable wins when both are set. Why not plain text in
  the config: the file is easy to share or back up by accident; a separate
  password file can be locked down on its own and is what Docker secrets
  use. Third source (DEC Q92): the global entry `postgresql-password` of
  the credential store (OS store or fallback file); the first-run UI (F)
  will write it.
- PostgreSQL server: the user runs it; stfu-ok never starts Docker. The
  sample `docker-compose.yml` starts `postgres:18-alpine` on
  127.0.0.1:5432 with database and user `stfu_ok` and the password from
  `db-password.txt` (git-ignored). Pool of 10 connections. No automatic
  backup before migrations (the server is the user's): back up with
  `pg_dump -h localhost -U stfu_ok stfu_ok > stfu_ok.sql`.
- Connection errors (DEC Q76): a failed connection ends the start, with no
  fallback to SQLite, as one German message naming host, port, database and
  user (never the password) and the kind of problem: server unreachable
  (SQL state 08001, 08006), sign-in refused (28P01, 28000, 08004),
  database missing (3D000), or other (with the driver's message). An
  unknown vendor, an invalid port or an unreadable password file end the
  start the same way. `DatabaseStartFailureAnalyzer` makes Spring Boot
  print the message and a German hint instead of a stack trace. The texts
  are in the bundle `i18n/persistence` of the adapter (German for now;
  F1 sets up the app-wide message source).
- Schema differences (`db/migration/postgresql/V1__schema.sql`): generated
  ids are `BIGINT GENERATED BY DEFAULT AS IDENTITY` there and `INTEGER
  PRIMARY KEY` in SQLite, both 64 bits. The adapter never writes an id
  itself; an explicit id would not move the PostgreSQL sequence (the move
  proposal below sets the sequences after copying).
- Tests (spec/11 "tests"): every JDBC contract (`Jdbc*Contract`, on top of
  the port contracts of `stfu-ok-testkit`) and the migration contract run on a
  SQLite file (`Sqlite*Test`, unit tests) and on PostgreSQL
  (`Postgres*IT`): one container per test run, a fresh database per test.
  `PostgresConnectionIT` checks the problem kinds against a real server,
  `PostgresPersistenceConfigurationIT` the wiring with
  `stfuok.database.vendor=postgresql`, `DatabaseChoiceIT` that the app reads
  `database.properties` and reports problems in German.
- Settings (DEC Q77, Q78, I2, P3): five groups, each behind its own outbound
  port with an in-memory fake and a contract: `AutoUploaderSettingsRepository`,
  `UpdaterSettingsRepository`, `PlaylistServiceSettingsRepository`,
  `EndActionSettingsRepository` (E12b, keys `endAction.*`),
  `TemplateSettingsRepository` (F3b, `templates.madeForKidsDefault`). Global,
  not account-scoped, in `app_setting` with one key per field
  (`autoUploader.stabilityPeriod` = `PT5S`; durations ISO, an empty text
  for "none"). Load gives the defaults until something is saved. An invalid
  stored value (unreadable, below a minimum, a port outside 1-65535) gives
  that field's default and a warning naming the key; unknown keys are
  ignored and kept. The AutoUploader reads the stored values each time a run
  starts (F3b, DEC P4); the settings dialog edits them through
  `SettingsPort`. The bandwidth limit stays in memory (Q36).
- JSON export (DEC Q79-Q81): `ExportPort.exportAll` (permission
  `EXPORT_DATA`) writes every account and the settings to a path the caller
  gives and returns the counts; a failed write is `EXPORT_FAILED` naming the
  target. Per account: the account, templates with every field, watch
  paths, queue entries, archive entries; then the five settings groups.
  Never tokens or passwords (none are in the database), never resume data,
  no playlist, category or language caches. The module
  `stfu-ok-adapter-export` writes it with Jackson 3: UTF-8, pretty-printed with
  `\n`, keys in a fixed order (`one-account.json` in its tests is the
  reference), instants and durations ISO-8601, enums by name, sets in enum
  order, null for a missing value. Every value is mapped by hand, so nothing
  reaches the file by accident. The account id stands once per account; the
  queue entry's version (optimistic concurrency only) is left out;
  `nextUploadSuggestion` is local ISO text without a zone, as stored. The
  file is written to a temp file in the target folder and then moved over
  the target, so an old export stays whole if writing fails. Menu entry and
  file dialog (default name `stfu-ok-export-<UTC time>.json`) come in an F
  step.
- Proposals (spec/11 open point, not implemented):
  `docs/analysis/10-import-and-move-proposals.md` describes importing the
  old JSON files (into the single default account, never tokens or the
  upload session) and moving from SQLite to PostgreSQL (a table copy with
  ids kept and sequences set after, not the export).

## Queue

- Job states (`core.domain.JobState`): the states of the old app without
  the unused Initializing, plus `INTERRUPTED` (resumable). `ERROR` is the
  "needs attention" state (DEC Q22a). After a restart, entries that were
  `RUNNING`, `BROKE` or `QUOTA_REACHED` become `INTERRUPTED` and keep their
  resume data (`QueueEntry.afterRestart`), so they no longer block the
  queue as in the old app.
- Commands (`QueueCommand`): pause, continue, cancel, retry, skip, unskip,
  reset; `QueueEntry.execute` returns null when the state does not allow
  one. Removing is a separate use case.
- `QueuePort` / `QueueService`: enqueue (idempotent by exact path; the
  entry takes the account of its template), filtered and paged listing
  (limit 1..500), commands and remove with the expected version. An
  outdated version gives `VERSION_CONFLICT` (category `CONFLICT`). Changes
  are announced as `QUEUE_ENTRY_ADDED`, `_CHANGED`, `_REMOVED` events.
  `uploadCandidates` (not on the port) gives the upload routine the ready
  entries in queue order.
- Queue order (step F2b, DEC N1-N6): every entry has a stored `position`
  (migration V6; older entries keep their order, position = id). A new
  entry, also one moved back from the archive, goes to the end. `move`
  (permission `CONTROL_QUEUE`) swaps an entry with the one before (`UP`)
  or after (`DOWN`) it in the whole queue, across accounts and states,
  through `QueueRepository.neighbour` and `swapOrder` (one transaction,
  both versions + 1, refused on an outdated version). Both entries are
  announced as `QUEUE_ENTRY_CHANGED`. The first entry cannot move up
  (`QUEUE_ENTRY_AT_START`), the last not down (`QUEUE_ENTRY_AT_END`),
  both `INVALID_INPUT`. The upload routine takes the next job in this order.
- Resume data (`ResumeData`) holds the opaque resume handle; it never
  appears in `toString` or in a port view.
- Ports: `QueueRepository` (version-checked `update`) and a minimal
  `TemplateRepository`, each with an in-memory fake and a contract test in
  the testkit. A queue entry's template is optional (DEC Q24c): without
  one, the empty default template applies.

## Archive

- The archive holds the videos that must not be uploaded (again): uploads
  that succeeded and files added by hand (SC7, DEC Q23, Q24).
  `ArchiveEntry` has no version; it never changes.
- `ArchiveService.archiveSuccessful` (not on a port, called by the upload
  routine in C7) moves a `SUCCESSFUL` queue entry into the archive right
  away; other states give `COMMAND_NOT_ALLOWED`.
- `ArchivePort`: list (by account, paged), add by hand (for the given
  account, without template, paths already archived are skipped), delete,
  and move back to the queue (a new `NOT_STARTED` entry for the entry's own
  account, or the entry already queued for that path). Changes are
  announced as `ARCHIVE_ENTRY_ADDED` / `_REMOVED` plus the queue events.
- `ArchiveRepository` with an in-memory fake and a contract test. The
  directory scan that marks all videos as uploaded comes with C5 (Q24f).

## Templates and template selection

- `Template` (`core.domain`) holds the fields of the old template
  (analysis/06 1.1) as data, with the old defaults; `Template.empty(account)`
  is the empty default template (id 0, never stored). Notification settings
  follow in C14 (DEC Q28a). New in E4a: `madeForKids` (DEC B3, a required
  yes/no, "no" by default; the global default for new templates comes with
  the options dialog in F3 and template creation in F5).
- `PathRules` is the case and separator rule of the running OS (DEC Q26):
  `WINDOWS`, `MACOS` (case-insensitive) and `LINUX` (case-sensitive); the
  adapter injects it. Filters are ";"-separated patterns with only `*` and
  `?` as wildcards, matched exactly (DEC Q27: "*.mp4" does not match
  "x.mp4x").
- `TemplateSelection` is the old closest-directory rule: distance 0 in the
  directory itself, steps up for subdirectories of a recursive directory,
  the earlier directory on a tie; a file outside never matches (SC6).
- `TemplateSelector` (`core.application`) gives the template of the
  closest directory, or the empty template for the caller's fallback
  account when nothing matches or the template is gone. The entry belongs
  to the template's account (spec/06).
- Watched directories: all eight search orders, a move target, and the old
  coupling (recursion off switches "search hidden" off, "search hidden" on
  switches recursion on).

## Template language and scripts

- `TemplateText` (pure core): `<name>` placeholders (trimmed, lowercased,
  nested pairs counted, looked up in the planned video of the file, unknown
  gives "") and `<<< code >>>` blocks (end at the first `>>>`). Unclosed
  ones stay as text; inserted text is not evaluated again (Q39a); every
  remaining `<` `>` is removed. `isWellFormed` and
  `Template.malformedFields` are the old validity check.
- `ScriptPort` (outbound): one `ScriptSession` per video gets only a
  `ScriptContext` with the 7 constants (`ScriptConstants`: file, filename,
  fileext with dot, filenameext, folder, foldername, template) and the
  extra-JAR list (global first, then the template's; empty and `//` lines
  ignored). Outcomes: value, compile error, runtime error, timeout (the
  adapter enforces it). `FakeScriptPort` stands in for core tests;
  `ScriptPortContract` holds both to the same outcomes.
- `TemplateEvaluator`: preparation script, title (cut to 100), description
  (5000), thumbnail, tags (text cut to 500, split at ",", trimmed, empties
  dropped, Q39b) on one session; plain settings copied, playlist only when
  switched on. A failing block or script gives "" and one WARNING with
  template, field, block and reason, never code or results (QL14, Q39c).
- `VideoQueuing`: the queue port, the AutoUploader and the archive's move
  back queue videos with these details (a manual archive entry gets the
  template of its path among its account's directories; one uploaded with
  a template comes back without applying it, DEC Q40); `ScriptSessions` keeps the session until `cleanup` (C12
  triggers it) or until the entry leaves the queue, and recreates it after
  a restart (SC13, Q39e).

### Script runtime (`stfu-ok-adapter-script`, step E1)

- Engine (DEC Q83): `KotlinScriptPort`, one K2 REPL session per video, so
  values, functions and variables of the preparation script and earlier
  blocks are visible later, up to the cleanup script. The K2 REPL compiler
  is public only in an experimental `impl` package of Kotlin 2.5.0
  (`K2SnippetCompiler` wraps it); a Kotlin update may break it, and the
  adapter tests show that. The stable host API has no shared state.
- Script definition (`StfuScriptDefinition`): default imports of the
  built-in functions, `java.io.*` and `java.nio.file.*` (Q85); compiled
  against the Kotlin standard library, `stfu-ok-script-api` and the extra
  JARs only. The 7 constants are `val`s that read their values from
  `ScriptEnvironment`, so compiled code does not depend on them; a `"` or
  `$` in a template name is harmless (the old app broke).
- Built-in functions (`stfu-ok-script-api`), in both spellings (Q85):
  `ReadFile`/`readFile(path)`: UTF-8, BOM dropped, "" when it is no
  existing file (also a directory, as the old `File.Exists`), other read
  errors are runtime errors. `FindNumber`/`findNumber(input, numberToFind
  = 1)`: digits 0-9, "," or "." only between two digits, one per number,
  "" when there are fewer numbers or n < 1 (Q86, deliberate difference:
  "Teil 3, Folge 4" gives "3" then "4"). `RemoveLeadingZeros`/
  `removeLeadingZeros`: "007" gives "7", "000" gives "0".
- Outcomes: the last expression's value as text, "" for a statement, Unit
  or null; a compile error names the compiler's messages and lines; a
  runtime error names the exception (also a failing `toString`). A session
  goes on after both.
- Timeout (Q84): `stfuok.scripts.timeout` (application.yaml, default 10s,
  at least 1 s; lower values are raised and logged) for each run,
  compiling included. Each session runs on its own daemon thread. On
  timeout the thread is interrupted (a waiting script ends) and the
  session is spoiled: later runs give "an earlier script of this video
  timed out" without running.
- Tests and machine speed (E5b, DEC D1, D2): the timeout clock starts
  before compiling, and a fresh compiler takes seconds on a busy machine,
  so tests on the real clock failed under load (for example
  `ExtraJarsTest.theCompilerGetsTheCopiesOnly`, 5 of 5 runs). The port
  waits through an internal `RunTimer`; tests that are not about the
  timeout use a timer without limit, timeout tests let the time run out
  only once the script has written a "started" file, and the real timer
  has its own tests. `ScriptIT` runs with a 5 min ceiling. The remaining
  30 s guards wrap only steps that take milliseconds when the code is
  right.
- Compile cache: in memory, keyed by the extra JARs (path, size,
  modification time, Q87) and the chain of code a snippet ends, so the same
  template compiles once and every later video only evaluates. A session
  that leaves a cached chain lets its own compiler catch up first. At most
  1000 chains, least recently used out.
- Extra JARs (QL2, Q87): global list first, then the template's; a relative
  path is resolved against the app data folder (beside `stfu-ok.db`); an entry
  that is no readable JAR is skipped with one WARNING naming template and
  path. The JARs join the compile classpath and a class loader per session;
  for two JARs with the same class the first wins. The global list is not
  stored yet (empty in the wiring; storage and editing come with the F
  views).
- JAR copies: compiler and class loader use a private copy of each listed
  JAR in `script-jars/` in the app data folder, one folder per JAR version
  (path, size, modification time). The Kotlin compiler keeps the JARs of
  its classpath memory-mapped as long as the JVM runs, and Windows cannot
  replace or delete a mapped file; with copies the user can always replace
  a listed JAR. Copies of an earlier run are removed when the app starts
  (a copy another process still holds stays until a later start). A JAR
  that cannot be copied is skipped with a WARNING, like an unreadable one.

#### What scripts can do (sandbox approach and limits)

Scripts are trusted code in the app's process (DEC Q7). What the app does:
- They see only the JDK, the Kotlin standard library, `stfu-ok-script-api`
  and their extra JARs: the app's own classes (Spring, persistence, the
  YouTube and credential adapters) are neither on the compile classpath
  nor loadable at run time (`ScriptParentClassLoader`). They receive no
  account, token or password (spec/06 rule 10).
- Every run has a timeout; a failing script never stops the AutoUploader
  (QL14).

What it cannot prevent (there is no Security Manager in Java 25):
- Scripts can read, write and delete any file the user can, start
  processes, open network connections and read environment variables,
  including the database file, the credential fallback file (`credentials.enc`) or the
  PostgreSQL password file. Extra JARs have the same power.
- A script that ignores interruption keeps running in the background after
  its timeout, using CPU, until the app ends (a Java 25 thread cannot be
  stopped).
- `System.exit` in a script ends the app.

Only scripts and JARs from trusted sources belong in a template.

#### Packaging notes (checked in G5)

- The compiler needs the Kotlin standard library and `stfu-ok-script-api` as
  real files on disk (it reads their code source location), not nested in
  another JAR; the packaged layout must keep them as plain JARs.
- `kotlin-compiler-embeddable` adds about 60 MB, and the compiler prints
  the `sun.misc.Unsafe::invokeCleaner` warning on Java 25 (section "JDK 25
  warnings and native access").

### Legacy C# Support (`stfu-ok-adapter-legacy-csharp`, phase CS)

On Windows, a template can run its scripts as C# with the Roslyn DLLs of the user's own installation of the old C#
stfu (DEC X12). This is a courtesy for power users, not the way to use stfu-ok; Kotlin is. stfu-ok ships no Roslyn and
no .NET. CS3 builds the core and the settings; the host (CS4), the C# ScriptPort (CS5) and the controls (CS6) follow.

- Each template has the flag `legacyCSharp` (column `template.legacy_csharp`, migration V16; off for every existing
  template). It decides which code runs, so only `updateScripts` changes it (EDIT_SCRIPTS). `update` keeps it,
  `duplicate` copies it, and the export writes it.
- The folder of the old installation is one value for the installation (`app_setting` key `legacyCSharp.folder`).
  `LegacyCSharpSupportPort` reads it (READ), saves it as given (EDIT_SCRIPTS) and checks the requirements of the saved
  folder each time it is asked.
- The requirements, in this order: Windows; the folder exists; `STFU.AutoUploader.exe` in it; in `lib` the four
  Roslyn DLLs with `System.Collections.Immutable.dll` and `System.Reflection.Metadata.dll`; `lib\STFU.Lib.Youtube.Automation.dll`;
  and the host runs a first script. The adapter checks only that the files exist (names without case); the host
  checks the assembly versions later. Until CS5 brings the host, a complete folder still gives "no host in this
  build".
- A flagged template whose requirements are met runs its preparation script, its `<<< >>>` blocks and its cleanup
  script on one C# session per video. That session gets the constants and only the template's own list, here the
  referenced assemblies; the global extra-JAR list does not apply. Problems are logged as for Kotlin.
- When a requirement is missing, the template stays usable: no script runs, every `<<< >>>` gives "", and `<field>`
  and the other values are filled. One warning per video names the template and the missing point.
- Everything sits in its own files (`LegacyCSharp*` in the core, `LegacyCSharpConfiguration` in the app, its own
  adapter module) and touches `TemplateEvaluator` in one place, so it can be removed later (DEC Q358).

#### The .NET host (step CS4)

- `stfu-ok-adapter-legacy-csharp/src/main/resources/ink/stroh/stfuok/adapter/legacycsharp/LegacyCSharpHost.cs` is a .NET Framework 4.8 console program in C# 5,
  built with the `csc.exe` that comes with .NET Framework (no .NET SDK, DEC Q369). It loads Roslyn from the old
  installation's `lib` folder (`AppDomain.AssemblyResolve` by simple name) and calls it by reflection. It ships no
  Roslyn and copies nothing of the old app.
- Protocol: one line per message over standard input and output, UTF-8, every text as Base64 of its UTF-8 bytes.
  - `host session <folder>`: `CONSTANT <name> <value>` and `ASSEMBLY <entry>` lines, then `START`. The host answers a
    `WARNING <entry>` per assembly that does not load, then `READY` (or `FAILED <reason>` and ends).
  - After that, each `RUN <code>` gets `VALUE`, `COMPILE_ERROR` or `RUNTIME_ERROR`. The end of standard input ends the
    host.
  - `host check <folder>`: one line, `MET` or `MISSING <requirement> <reason>`. It checks the Roslyn versions
    (1.3.1.0), the standard functions and `1 + 1`.
- A session runs the old order: the referenced assemblies (a path, a name, then the GAC), the parts of
  `StandardFunctions.GlobalFunctions` from the user's own `STFU.Lib.Youtube.Automation.dll`, the seven constants as
  `const string` (with `"` doubled, unlike the old app), then each run on one state. After an error the state stays
  as it was. A script's `Console.Out` goes to standard error.
- `LegacyCSharpHost` (Kotlin) is the client: `check(folder)` and `start(folder, context)`, which gives a session.
- Tests: the line encoding (`HostLinesTest`) and the pinned packages (`HostFixtureTest`) run everywhere.
  `LegacyCSharpHostIT` runs on Windows only. Its fixture compiles the host into `target/`, downloads the six Roslyn
  1.3.2 NuGet packages from nuget.org (checked against pinned SHA-256 hashes, cached in `target/nuget`) and lays out a
  folder like an old installation with a stand-in `STFU.Lib.Youtube.Automation.dll` of our own. CI runs it in the
  Windows job of `ci.yml` and in the short workflow `csharp-host.yml`.

#### The C# adapter (step CS5)

- The app builds the host itself (DEC Q372 a). `HostBuild` compiles the source from the module's resources with the
  `csc.exe` of .NET Framework (`%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe`) into
  `legacy-csharp/stfu-ok-legacy-csharp-host.exe` in the app data folder, beside stfu-ok.db. It builds again only when
  the source's SHA-256 changes. A missing csc.exe or a failed compile is requirement 6 (DOTNET) with the reason.
- `FolderLegacyCSharpRuntime` checks points 1-5 on the file system, then asks the host. A check or a start may take
  30 s, for the cold start of Roslyn.
- Each video gets its own host (DEC Q361 b), alive until its session closes (its cleanup, or the entry leaves the
  queue). When stfu-ok ends, the host's standard input ends and the host ends too. Each waiting host takes about
  60-75 MB.
- Runs follow the Kotlin rules (DEC Q84): at most `stfuok.scripts.timeout` per run (at least 1 s).
  - On a timeout the host is ended, and later runs give "an earlier script of this video timed out".
  - A host that ends by itself gives "the C# host ended".
  - A start that fails throws nothing: every run of that session names the reason.
- Each referenced assembly that does not load gives one log warning naming the entry.
- Tests: `HostBuildTest`, `LegacyCSharpHostTest` and `FolderLegacyCSharpRuntimeTest` (with a fake host) run
  everywhere. On Windows, `FolderLegacyCSharpRuntimeIT` (the real build), `LegacyCSharpSessionIT` (timeouts, a host
  that ends, the start timeout) and `LegacyCSharpScriptPortContractIT` (the ScriptPort contract) run as well.

#### The controls (step CS6)

- Templates window, tab "Kotlin-Scripting (Expertenmodus)", on Windows only (DEC Q362, Q365):
  - the last item is the checkbox "Legacy C# Support", with the line "Nur für den Übergang …" under it;
  - while it is ticked, a red message with a "⚠" in front names a missing requirement and what to do (palette
    colour `-stfu-warning-text`). The checkbox's accessible help holds the line and the message;
  - the check runs once per window, off the JavaFX thread; meanwhile it shows "Voraussetzungen werden geprüft …";
  - with the box ticked, the inner tab "C#-Standardfunktionen (read-only)" appears, and "Referenzierte JARs" becomes
    "Referenzierte Assemblies" (its chooser shows `*.dll`);
  - the box is saved with the scripts (`updateScripts`, EDIT_SCRIPTS).
  On macOS and Linux there is no box; a template that has the flag shows only the message.
- Settings dialog, on Windows only: the last group "Legacy C# Support" holds the folder of the old installation, with
  "Durchsuchen..." and the answer of the check. "Speichern" stores the folder after the other settings
  (`saveFolder`, EDIT_SCRIPTS). BUG4 (docs/test-lists/BUG4.md): a folder chosen with "Durchsuchen..." is checked at
  once, a typed one when the field is left (not on every character), before it is saved
  (`LegacyCSharpSupportPort.check(caller, folder)`, EDIT_SCRIPTS: it runs that folder's DLLs); a folder checked last
  is not checked again, and an answer for an older folder that comes late is dropped.
- The package needs nothing extra for it (DEC Q372 a); see the note at G1 in docs/PLAN.md.

## AutoUploader scan

- `FileSystemPort` (outbound) stats and lists directories; the testkit has
  `InMemoryFileSystem` and a contract test. The core does no file I/O.
- `DirectoryScanner` is the one scan routine (spec/07): filter (C4 rules)
  plus the old video extension list (case ignored, Q29g), no "_" file
  names (SC7, also in subdirectories), hidden directories only with
  "search hidden", recursion depth-first with subdirectories in name order,
  and the directory's search order over all its files (Q29b-d). An
  unreadable directory is skipped and logged through `System.Logger` (Q29e).
- `AutoUploaderService.initialScan(run)` scans the active directories that
  are not ignored this time, skips paths already in the queue or archive
  (one lookup each per directory, OS case rule, Q26/Q29i), and queues the
  rest with the template of the closest directory (fallback: the
  directory's account, Q29f), announcing each entry.
- `AutoUploaderPort.markAllAsUploaded` archives every found video of one
  directory that is not queued (old W8, Q24f/Q29h).
- Readiness (spec/07, Q30): a file is queued once size and modification
  time stayed the same for the stability period (`AutoUploaderSettings`,
  default 5 s, at least 1 s) and it can be opened for writing; a file
  already unchanged that long when found is ready at once. The duplicate
  check runs again just before queueing. Files on the ignore list
  (default `*.part;*.tmp;*.crdownload`) and hidden files are skipped.
- Change events (`FileChange`: created, modified, deleted, moved) go to
  `AutoUploaderService.fileChanged` during a run (`start`/`stop`). They
  follow the scan rules, including hidden subdirectories only with "search
  hidden". Each waiting file has one pending check (debouncing); delete
  drops it, move follows it, changes after queueing cause nothing.
- `SchedulerPort` (outbound) runs delayed checks; the testkit's
  `ManualScheduler` runs them on the test clock.
- Directory modes (spec/07 Fallback, Q31): at start each directory is
  NATIVE (registered with the outbound `DirectoryChangeSource`), POLLING
  (registration failed; scanned with the same routine every polling
  interval, default 10 s, at least 2 s) or UNAVAILABLE (missing). An
  "unavailable" signal or a polled directory found missing makes it
  UNAVAILABLE: its subscription ends and its waiting files are dropped. It
  is probed every polling interval; when back, native watching is retried
  (NATIVE plus an immediate scan, else POLLING). A polled directory is not
  registered again during the run. Every mode change is logged and
  announced (`DIRECTORY_MODE_CHANGED`); `AutoUploaderPort.directoryModes`
  shows them. The testkit's `FakeDirectoryChangeSource` sends events and
  signals by hand. `DirectoryChangeSourceContract` (testkit, E9) holds the
  scenarios every real source must pass on real temporary directories; it
  is proven on a test-only snapshot source and run by E10's native adapters.
- The adapters call the core on one single-thread executor (Q31h).
- The production context has the real `FileSystemPort` (`NioFileSystem`,
  E9) but no `PathRules`, `SchedulerPort` and `DirectoryChangeSource` beans
  yet; the adapters bring them.
- Safety rescan (spec/07, Q16, Q31): NATIVE directories are scanned again
  with the one scan routine every `safetyRescanInterval` (default 10 min,
  at least 1 min, null = off), staggered (directory i of n first at
  interval * (1 + i/n)), at once after an overflow signal, and after
  `systemResumed()` (the JDK has no resume signal; the scheduler adapter
  will detect a wall-clock jump). Polled and unavailable directories are
  not rescanned; a directory back in native mode is scanned at once and
  rescanned again. One guard per directory: a scan request during a scan
  becomes one follow-up scan. A video found by a rescan that no event
  reported is logged as a warning and counted (`missCounts`); 3 misses
  within 60 min (`missesForPolling`, `missWindow`) switch the directory to
  polling. Misses of an overflow rescan are only counted, never switch
  (DEC Q32 b). A stop ends a running scan without effect; a directory that
  vanishes during a rescan becomes unavailable.
- Cost: a scan reads no file contents, lists each directory once, and
  checks the found paths against queue and archive in one lookup each.
  Very large trees and network shares cost one listing per directory per
  rescan; a share without native watching is polled instead. Scans run on
  the adapters' single core thread (Q31h).

### File system adapter (`stfu-ok-adapter-filesystem`, step E9)

- Polling stays in the core (DEC Q113 overrides spec/07 "one polling
  adapter"): when `watch()` fails, the core scans the directory through
  `FileSystemPort` every polling interval and reports POLLING. E10's
  selection component chooses only among native mechanisms and returns
  Failed to let the core poll.
- `NioFileSystem` is the `FileSystemPort` on java.nio. `stat` gives null
  for a missing or unreadable entry; `list` leaves out children that vanish
  meanwhile (or are broken links) and reports an unreadable directory with
  the exception's kind and message; hidden is `Files.isHidden` (leading dot
  on Linux and macOS, the DOS attribute on Windows). `canOpenForWriting`
  opens the file for writing and tries a lock: Windows refuses while a
  program writes without sharing (the old app relied on this); Linux and
  macOS only notice programs that lock the file, so there the stability
  period does the work. `move` never replaces a target (across volumes
  java.nio copies and deletes); `createDirectory` creates missing parents.
- Tests on real temporary directories (`*IT`, run on Linux, Windows and
  macOS in CI): `NioFileSystemIT` runs `FileSystemPortContract`
  (unreadable directory by POSIX permissions or a Windows deny ACL, a
  locked file held by a `FileChannel` lock); `PollingOnRealDirectoriesIT`
  runs the AutoUploader with native watching refused, on the test clock
  (files are stamped with its time, nothing sleeps): a 48 MiB file written
  in pieces over two polls is queued once after it stops growing, 300
  files at once are each queued once, a deleted directory is unavailable
  and polled again with its new file when it returns, a renamed one is
  unavailable. `SnapshotDirectoryChangeSourceIT` (testkit) proves
  `DirectoryChangeSourceContract`.

### Native directory monitoring (`stfu-ok-adapter-filesystem`, step E10)

- Verified in the JDK 25 source (jdk25u), not assumed: Linux `LinuxWatchService`
  is inotify (one watch per directory, no FILE_TREE, OVERFLOW on queue
  overflow, "User limit of inotify watches reached" at the limit); Windows
  `WindowsWatchService` is ReadDirectoryChangesW (FILE_TREE supported, 16 KB
  buffer, ERROR_NOTIFY_ENUM_DIR gives OVERFLOW); macOS has only
  `PollingWatchService` (a scan every 2 s), so it is not native there.
- `NativeDirectoryChangeSource.forOs` is the selection component (DEC F4):
  Linux inotify and Windows ReadDirectoryChangesW through
  `WatchServiceDirectoryChangeSource`, macOS `FsEventsDirectoryChangeSource`,
  any other OS Failed, so the core polls. A JDK watch service that is not
  the expected native class gives Failed; every registration error becomes
  Failed with its reason. The app logs the mechanism at startup.
- WatchService source (DEC F2, F3, F5): Linux registers every readable
  subdirectory (links not followed) and lists a new one right after
  registering it, so files written before are reported as created; a
  subdirectory moved away is dropped; after an overflow missing
  subdirectories are registered again. Windows watches recursively with
  `com.sun.nio.file.ExtendedWatchEventModifier.FILE_TREE` (module
  `jdk.unsupported`, needed in the jlink image). The JDK reports no rename
  of the watched directory, so its parent is watched too (non-recursive);
  without a parent (drive root) and for a renamed ancestor on Linux the
  safety rescan finds the missing directory. On Windows the open watches
  block renaming the watched directory's parent and grandparent while a run
  lasts. A new subdirectory that cannot be watched later (watch limit) is
  logged and reported as unavailable; the core's new watch then fails and it
  polls.
- FSEvents source (DEC F1): own FFM binding to CoreServices (no new
  dependency; directory-watcher ignores the dropped-events and root-changed
  flags). One stream per watch, flags file events, no defer and watch root,
  latency 0.3 s, all streams on one serial dispatch queue, one upcall stub
  for the process. `FsEventsMapping` (a pure function, tested on every OS):
  must-scan-subdirs and dropped events give overflow, root changed or an
  unmounted volume above the directory give unavailable; for items the
  path existing now decides created (created or renamed) or modified,
  else deleted; real paths (/private/var) are reported below the directory
  as the core gave it.
- Threading (DEC F6): one watch service and one daemon thread `stfu-ok-watch`
  per source (FSEvents: the dispatch queue); listener calls only through
  the executor given (the core executor in the app), never after cancel,
  not even calls already handed over. The bean is closed at shutdown.
- Tests: `NativeDirectoryChangeSourceIT` runs `DirectoryChangeSourceContract`
  (16 scenarios, now with existing, renamed and deleted subdirectories,
  nested watches and two watches on one directory) plus "deleted and
  created again is unavailable" on the OS's mechanism;
  `WatchServiceDirectoryChangeSourceIT` covers the executor, cancel,
  shutdown, a non-native watch service and registration errors;
  `NativeSafetyRescanIT` runs the AutoUploader on the native source behind
  a wrapper that drops file changes: a dropped file is queued only by the
  safety rescan, three misses within the window switch to polling, without
  dropping the native event queues the file before any rescan, a deleted
  directory is unavailable and watched natively again when it returns.
  Seen on Linux only; Windows (ReadDirectoryChangesW) and macOS (FSEvents)
  run in CI and have not been seen running yet.

## Publish scheduling

- `PublishTimeCalculator` (domain, local times) ports the old rules
  (analysis/06 2.2): each video takes the next entry of the publish time
  list in list order, at its next occurrence after the previous time plus
  that entry's skip days; a past start moves forward. Deliberate
  differences: no endless loop (SC12), a preview changes nothing (R-S4),
  the chosen start slot is used (SC8), and when skip days leave no entry
  the next one is taken (Q42c).
- `PublishSchedule` takes now from the injected clock and converts to an
  instant in the clock's zone (Q42a); a nonexistent local time moves later
  by the gap, a doubled one takes the earlier offset (Q42b).
- AutoUploader: `AutoUploaderRun` carries `StartOptions` per directory
  (upload private, start date, start index) and global defaults for the
  rest (SC8, Q42e). At the run start each directory whose template
  publishes (private, "publish at" on, times set) gets one schedule from
  the start date, else the suggestion, else the next full hour (Q42g).
  Each queued video advances the suggestion and saves it through
  `TemplateRepository.saveNextUploadSuggestion` (SC11 a); the last save
  wins. "Upload private" forces private without publish time. The
  start-times dialog and the add-videos dialog come later (Q42f).

## Post-upload actions

- The move target is decided when a video is queued and stored on the
  entry (`QueueEntry.moveTarget`, DEC Q43): the AutoUploader takes the
  directory that found the video, the queue port the nearest directory of
  the entry's account; only directories with "move after upload" count.
- After a successful upload `UploadRoutine` runs `PostUploadActions`
  synchronously before the next job (Q45): the cleanup script on the
  session kept since queueing, then `MoveAfterUpload`; then the entry is
  archived with its final path and one `QUEUE_ENTRY_COMPLETED` event
  follows (for end actions and notifications).
- `MoveAfterUpload` (analysis/05 2.5, Q46): a video that is gone is
  skipped, a missing target directory is created, a taken name becomes
  "<name> (2)<ext>", "(3)", ... (a leading dot counts as extension, like
  .NET). `FileSystemPort.move` never overwrites; `createDirectory` creates
  parents. Deliberate difference: a failure (move or cleanup) is logged at
  WARNING with the paths; the job stays successful, no notice.
- An entry moved back from the archive with its template runs no cleanup
  script and no move (`runsCleanup = false`, Q44); a manual archive entry
  moved back gets its template by path and is treated like a new one.

## Upload pipeline

- `UploadPort` (outbound, asynchronous): starts one step of a job for its
  account and reports confirmed bytes and the outcome (success with video
  id, failure, quota, authorization failure, rejected) on the core executor
  (Q33d). The testkit's `FakeUploadPort` finishes steps by hand;
  `UploadPortContract` holds for it and the YouTube adapter.
- `StepOutcome.Rejected` (spec/05, DEC B4): YouTube refused the request
  itself; the job becomes ERROR (`UPLOAD_FAILED`) at once, without retry;
  the adapter logs the reason. A rejected thumbnail step gives
  `THUMBNAIL_REJECTED` instead (DEC Q104); its German text goes into the
  bundle together with the other job error texts when the views show them.
- `UploadRoutine` runs one job at a time in queue order. A job whose
  video file is missing at its turn becomes ERROR (VIDEO_FILE_MISSING)
  and the next one starts (Q48; the old app let it wait, so it held back
  the end of a run). Steps in the old code's order (Q33a): video,
  thumbnail (skipped without one or when the file is missing), details,
  playlist (skipped without playlist), playlist service (disabled in v1).
  Finished steps and the video id are kept on the entry; a successful job
  goes to the archive at once.
- Retry (`UploadRetry`, ADD 5): up to 10 attempts with 90 s between them
  (job BROKE meanwhile); progress resets the count; then ERROR with
  `JobError.UPLOAD_FAILED`. An authorization failure is ERROR at once
  (`AUTHORIZATION_FAILED`). Quota: QUOTA_REACHED until the next midnight in
  America/Los_Angeles plus 1-59 random minutes; it counts as an attempt and
  holds back only that account's jobs (Q33e, Q33f).
- Pause, cancel or removal free the slot and stop the running step or
  wait; a continued job goes on at the step where it stopped; cancel and
  reset start it over. `stop()` interrupts the running and waiting jobs.
- `QueuePort.editDetails` stores `VideoDetails` and reopens the finished
  steps the change affects (thumbnail, details incl. tags, playlist); a
  step that ran with the old details runs again after the pipeline (Q33b).
- Changed fields (SC16 (a), SC17): the entry keeps the `DetailField`s
  (title, description, tags, category, language, license, privacy, publish
  time, embeddable, public stats, made for kids) changed since the last
  successful details step and passes them in `StepRequest.changedDetails`.
  After the video step every field counts as changed, so the details step
  sends them all once, like the old app's update after each upload; edits
  add their fields; a successful details step keeps only the fields edited
  while it ran. Stored (V3) and exported with the entry.
- Resume (spec/05, Q34): the video step reports `UploadProgress` with an
  opaque resume handle; each report stores `ResumeData` (handle, confirmed
  bytes, file size and modification time from the session start, time) and
  announces `UPLOAD_PROGRESS` without the handle; a report of 0 bytes (a
  session that just started) is stored but not announced, so the taskbar
  stays "indeterminate" (DEC C3, Q54). Retries, continue and the
  first start after a crash (busy jobs become INTERRUPTED) pass the handle
  back in `StepRequest`. A changed file or `StepOutcome.SessionExpired`
  drops the handle and starts over, with `JobNotice` RESTARTED_FILE_CHANGED
  or RESTARTED_SESSION_EXPIRED in the view; never a failure, and an expired
  session is not an attempt. A finished video step clears the handle; the
  adapter reports an upload that finished unanswered as a success.
- Bandwidth limit (ADD 5, Q35-Q38): `BandwidthLimitPort` (read: READ,
  set: CHANGE_CONFIGURATION) holds `BandwidthLimit(enabled, bytesPerSecond)`,
  off with 1,000,000 B/s at every start, in memory only like the old app.
  A limit below 1 B/s is set as 1 (DEC Q41). The one
  global limit goes as bytes per second (null = none) in `StepRequest` to
  video and thumbnail steps; a change reaches the running upload at once
  through `RunningStep.changeBandwidthLimit`. The UI converts kB/s, MB/s
  (speed limit row, step F3c).
- `VideoDetails` also carries the insert options `notifySubscribers`,
  `autoLevels`, `stabilize` (they only matter for the insert, so changing
  them reopens no step) and `madeForKids` (DEC B3, a details field), all
  copied from the template.
- The production context holds the YouTube adapter as `youTubeUploadPort`
  and the single-thread `coreExecutor` (thread `stfu-ok-core`, Q31h); the app
  tests' fake upload port is `@Primary` over it. The routine is not yet
  started in production (file system and scheduler adapters are missing).

## YouTube video upload

`GoogleUploadPort` (step E4a) runs the video step as a resumable
`videos.insert` on a virtual thread per step, with the channel's token
(`GoogleAuthorization.withYouTube`), resumes it (step E5), and runs the
details step (step E4b), the playlist step (step E6a) and the thumbnail
step (step E6b).

- Thumbnail (SC2, DEC Q103, Q104): the file goes to `thumbnails.set`
  unchanged in one request (no gzip), read no faster than the global
  limit (Q37). Checked first, without a call: JPEG or PNG by its first
  bytes (not by its name; the type sent comes from them), 4 bytes to
  50 MiB (Google's limits; 2 MiB applies only to Movies videos, and
  YouTube's own 400 invalidImage or 413 uploadTooLarge is rejected the
  same way). A failed check, those answers and 403 forbidden (the channel
  may not set custom thumbnails) end the step as `Rejected`. A missing
  file is skipped by the core, as before.
- A 429 (for example uploadRateLimitExceeded: too many thumbnails
  recently) ends any step as `Failed`, so the step retry tries it again
  later; B4's `Rejected` is only for requests that would fail again.

### Thumbnail previews (`stfu-ok-adapter-image`, step E6b)

The old app's ThumbnailLoader only made previews (queue view, 192x108
pictures in mails); the upload never used it (SC2). The outbound
`ThumbnailPreviewPort` (plain types: file, width, height in; PNG bytes or
null out) does the same for the views (F) and mails (E7):

- The image is scaled to fit the box with its aspect ratio kept and the
  rest of the box transparent (DEC Q105; the old app stretched it); a
  small image is scaled up. Bicubic interpolation, quality rendering.
- A missing file or one that is no readable image gives null; the view
  or mail shows its own placeholder text (the old app drew a bundled
  "Kein-Thumbnail" picture).
- Library (DEC Q12, Q105): the JDK's ImageIO and Java2D read JPEG, PNG,
  GIF and BMP and scale without an extra dependency; TwelveMonkeys
  `imageio-webp` adds a WebP reader as an ImageIO plugin (the old app
  could pick WebP thumbnails through an ImageProcessor plugin). It is a
  small, maintained, pure-Java library (no native code to package per
  OS) that plugs into ImageIO through its service registry, so no code
  depends on it directly. The test resource `blau.webp` (40x20, lossless,
  36 bytes) was made with ImageMagick.

- Own resumable protocol (DEC C1): Google's Java client cannot resume a
  stored session (`MediaHttpUploader.upload` always starts a new session
  and keeps the session address private; the .NET client has `Resume`).
  So the adapter speaks YouTube's resumable upload protocol itself, on the
  library's transport (token and refresh, timeouts, retries), for new and
  resumed uploads alike: a POST starts the session with the metadata, PUTs
  send the chunks with `Content-Range`, a 308 tells the confirmed range, a
  200 or 201 brings the video. A 308 is never followed as a redirect; a
  session YouTube moves (Location on a 308) is followed.

- Fields (analysis/03 1.3): title, description, tags, category,
  `defaultLanguage` and `defaultAudioLanguage` (same value), privacy,
  license (`youtube`, `creativeCommon`), embeddable, public stats,
  `publishAt` only when set, and `selfDeclaredMadeForKids` (always, DEC
  B3); `part=snippet,status,contentDetails`; query flags
  `notifySubscribers`, `autoLevels`, `stabilize`. A video without category
  or language gets 20 and `de-de` (old defaults); other unset fields are
  not sent. Deliberate difference: `publishAt` goes as a UTC instant
  (RFC 3339), not as local time with offset.
- Headers: `Slug` is the file name without non-ASCII characters; the type
  comes from the extension: mp4, m4v, mov, avi, wmv, flv, mkv
  (`video/x-matroska`), webm (`video/webm`), mpg/mpeg, 3gp, ts, otherwise
  `application/octet-stream` (deliberate difference: mkv and webm were
  octet-stream).
- Chunks: `stfuok.youtube.chunk-size` (default 10 MB, a Spring data size
  such as `--stfuok.youtube.chunk-size=4MB`), rounded down to steps of
  256 KiB, at least one. Every chunk YouTube confirms is reported as
  progress, always with the resume handle.
- Resume handle (spec/05, DEC C2, C3): the session address, opaque to the
  core, reported right after the session starts (0 bytes) and with every
  confirmed chunk; never logged, exported or shown. A stored handle that
  is not an https `*.googleapis.com/upload/youtube/v3/videos` address is
  never called (`SessionExpired`), so the token goes nowhere else.
- Resume: with a handle the step first asks for the status (empty PUT,
  `Content-Range: bytes */<size>`, as Google's guide describes it), then
  reports the confirmed bytes and sends only the rest in that session:

  | Status answer | Result |
  |---|---|
  | 308 with `Range: bytes=0-n` | goes on from byte n + 1 |
  | 308 without Range | nothing stored yet: from byte 0, same session |
  | 200 or 201 with the video | the upload had finished but its answer was lost: `Succeeded` with the video id, no byte sent (fixes R3) |
  | 404, 410, any other 4xx, an unreadable Range | `SessionExpired`: the core starts over with a notice (warning logged with the reason, never the address) |
  | 401 after a refused refresh | `AuthorizationFailed` |
  | 403 quota or upload limit | `QuotaExceeded`; the handle stays |
  | 5xx, network failure | retried in the request, then `Failed`; the handle stays |

  Deliberate differences (DEC C4): the old app sent the file again from
  byte 0 in the same session after an unreadable answer and restarted
  silently after other errors. A chunk answered with 404 or 410 also ends
  as `SessionExpired`. A 308 with `Retry-After` (seconds) waits that long,
  at most 32 s.
- Session lifetime (DEC C5): YouTube documents none ("a finite lifetime");
  the owner remembers about 24 hours, Cloud Storage documents one week.
  The app checks no age; the status query decides. After a long wait (for
  example a quota wait until the next day) an expired session is the
  normal case: a new upload from byte 0 with the notice
  RESTARTED_SESSION_EXPIRED, never a failure.
- Bandwidth limit: the file is read no faster than the request's limit,
  counted from the start or from the last change; a change applies to the
  running upload at once.
- Cancel: the next read of the file fails, nothing is retried, and no
  progress or outcome reaches the listener, also none that was already
  waiting on the core executor.
- Retries within a request: server errors (5xx) and network failures are
  retried after waits of 1, 2, 4 ... at most 32 s (with random spread), for
  at most 2 minutes; after a failed chunk the retry is a status query, and
  the upload goes on from the byte YouTube confirmed (also when it kept
  fewer bytes than it got). Then the routine's retry (90 s, 10 attempts) takes over.
- Outcomes: 403 `quotaExceeded`, `dailyLimitExceeded` or
  `uploadLimitExceeded` (DEC B2) is QuotaExceeded; 401 after a refused
  refresh, or no token, is AuthorizationFailed; any other 4xx is Rejected;
  5xx and network failures after the retries are Failed; an unexpected
  exception is Failed (logged). Reasons hold status, YouTube's reason and
  message, never the token or the upload address. Every outcome but
  success is logged as a warning.
- Results reach the listener on the core executor (Q31h).
- Details step (E4b, SC17, analysis/03 3.4): reads the video
  (`videos.list`, `part=snippet,status`), puts only the changed fields over
  it with the values the insert would send (unset category and language
  get 20 and `de-de`, an unset publish time removes the planned one, a
  changed language sets both languages) and sends it back with
  `videos.update` (`part=snippet,status`). Everything else on YouTube,
  also fields the app does not manage or changes made in YouTube Studio,
  stays. The old app overwrote snippet and status without reading them.
  A video missing on the channel, or a request without video id, is
  Rejected. Its answers map like the insert's (quota, 401, other 4xx, 5xx
  and network failures with the same retries in the request).

### Optional test against the real YouTube API

`RealYouTubeTest` lives in `stfu-ok-adapter-youtube/src/real-api-test/kotlin`
and is compiled and run only with the Maven profile `real-api`; CI never
uses it, and the normal build never sees it (the profile builds into
`target/real-api`). It needs a browser, a test channel, the developer's
Google client (`STFUOK_GOOGLE_CLIENT_ID` and `STFUOK_GOOGLE_CLIENT_SECRET`, or
`-Dstfu.google.client-file=...`) and a short video file:

```
mvn install -DskipTests
mvn -Preal-api -pl stfu-ok-adapter-youtube test -Dstfu.real-api.video=/path/to/short.mp4
```

It prints the sign-in address (and opens the browser), keeps the token in
memory only, uploads the video as private with a publish time a week
ahead, reads it back and writes the fields the insert did not take to
`target/real-api/insert-report.txt` (the evidence for SC16 (b)), runs the
details step with every field and checks that YouTube then has them all.
A second test (the video must be larger than 512 KiB) cancels an upload
after its first 256 KiB chunk and resumes it with the reported handle; it
checks that the upload went on in its session and ended with a video.
Both delete their videos; one sign-in serves both, and the token is
revoked at the end. It uses part of the project's daily
quota. Without the video property it fails at once with a message.

## Notifications

- Four events (ADD 7): VIDEO_FOUND, UPLOAD_STARTED, UPLOAD_FINISHED,
  UPLOAD_FAILED. A template's `NotificationSettings` (desktop events, mail
  events, mail receiver; old defaults: desktop finished and failed) are
  copied to a video when it is queued (DEC Q49); a video moved back with
  its template gets the template's current settings.
- `NotificationService` decides per event by the video's settings and
  calls `DesktopNotificationPort` and `MailNotificationPort` with a
  `VideoNotification` (event, account, file, details, error only for
  failures); the adapters render the German texts (mail: escaped HTML,
  SC15). No mail without a receiver. A failing or throwing adapter is
  logged (event and file, never the receiver) and never affects uploads.
- Triggers (SC15, one rule for desktop and mail): "found" for every video
  queued by the AutoUploader or by hand (also moved back); "started" once
  per job (`QueueEntry.uploadStarted`); "finished" after the post-upload
  actions with the final path; "failed" when the job becomes ERROR, with
  its reason. "finished" and "failed" go out before the event that may
  end the run and close the program. The test context uses fakes for
  both (they win over the real adapters, which the context also holds).
- Mail adapter (E7, DEC Q108-Q111, SC15): `GmailNotificationPort` in
  `stfu-ok-adapter-youtube`. Every mail goes out with the ONE global mail
  login (DEC Q97, entry `google-mail`), not with a channel's token; without
  it a mail fails with "mail login: no token stored" in the log. The port
  returns at once; one background thread ("mail-notifications") writes,
  builds and sends the mails in order. `NotificationMailWriter` writes the
  German mail from the bundle `i18n/mail` ("du", the old subjects and
  layout, header color per event, "Hallo {channel title},", every value
  HTML-escaped, Sichtbarkeit in German, publish time dd.MM.yyyy HH:mm in
  the system zone or "keine Veröffentlichung geplant", description cut to
  497 characters plus "..." over 500, line breaks as `<br>`, tags joined
  with ", ", the old closing and "strohi"). The failed mail has no
  settings table but the job error's German text (`jobError.*`, for the F
  views too) and the log folder. The 192x108 preview from
  `ThumbnailPreviewPort` travels as an inline image (`MimeMail`:
  multipart/related, Content-ID `thumbnail`; Gmail's web client does not
  show `data:` images), else "Kein Thumbnail" as text. `GmailSender` posts
  the raw message to `users.messages.send` ("me"; Gmail fills in the
  sender). Failures (no login, refused token, 4xx/5xx with reason, network)
  are logged at WARNING with event and video file, never the receiver (an
  invalid address is "the receiver is no valid address") or a token, and
  never retried. At the end the adapter waits at most 30 s for queued
  mails and logs how many were dropped; a mail after that is refused.

### Desktop notifications (`stfu-ok-adapter-desktop`, step E8)

How a notification reaches the desktop on each system (DEC E1):

| Way | Windows | macOS | Linux | Used |
|---|---|---|---|---|
| AWT `TrayIcon.displayMessage` | system notification from the tray icon | Notification Center since JDK 10 ([JDK-8187639](https://bugs.openjdk.org/browse/JDK-8187639), [JDK-8195735](https://bugs.openjdk.org/browse/JDK-8195735)); permission prompt ([JDK-8264786](https://bugs.openjdk.org/browse/JDK-8264786)) | needs the old XEmbed tray: unsupported on Wayland/GNOME ([wakefield-dev](https://mail.openjdk.org/pipermail/wakefield-dev/2024-March/000152.html), [client-libs-dev](https://mail.openjdk.org/pipermail/client-libs-dev/2024-April/019751.html)), broken on KDE Plasma 6.6 ([KDE 495064](https://bugs.kde.org/show_bug.cgi?id=495064), [JDK-8266423](https://bugs.openjdk.org/browse/JDK-8266423), [JDK-6438179](https://bugs.openjdk.org/browse/JDK-6438179)) | Windows, macOS |
| D-Bus `org.freedesktop.Notifications` (dbus-java 5.2.2, DEC Q88) | - | - | every desktop (GNOME, KDE, XFCE, ...), Wayland and X11, no tray needed | Linux |
| `osascript` "display notification" | - | shown as "Script Editor", needs its permission | - | no |
| ControlsFX / dorkbox | ControlsFX draws popups inside the app window only; dorkbox brings its own large tray stack | | | no |
| native toasts (WinRT, UNUserNotificationCenter) via FFM | need an app identity (AppUserModelID, signed bundle), which exists only after packaging (G) | | | later |

- Choice (`DesktopChoice`, once at startup, logged at INFO): a headless JVM
  shows nothing; Windows and macOS use the tray when
  `SystemTray.isSupported()`; every other system uses D-Bus when a
  notification server answers on the session bus (`GetCapabilities`),
  never the AWT tray. Otherwise notifications are off
  (`NoOpDesktopNotifications`, `show` returns Done) and the log says why.
  The `Launcher` sets `java.awt.headless=false` unless given with `-D`
  (Spring Boot would set it to true).
- Texts (DEC E4, bundle `i18n/desktop`): the old German titles and texts
  (`Upload abgeschlossen!`, `Das Video '{title}' wurde erfolgreich
  hochgeladen.`, ...); a blank title gives the file name; the failed text
  has no reason (the mail and the log have it).
- D-Bus (`DBusDesktopNotifications`, `NotificationsSession`): own,
  unshared connection; `Notify` with app name "stfu-ok", no icon, no
  actions, urgency normal, 10 s; the body is escaped (`&`, `<`, `>`) only
  when the server announces "body-markup".
- Tray (`TrayDesktopNotifications`, DEC E3): since KB4 the notifications use
  the app's tray icon (`AwtAppTray` of stfu-ok-desktop-tray, with its menu); with
  "Kein Tray-Symbol sichtbar" on they add a bare icon at the first
  notification. A 16x16 red square with a white "S" drawn in code until
  packaging brings the app icon. Messages use the type INFO.
- Threads (DEC E5): `show` returns at once. D-Bus calls run on one daemon
  thread ("desktop-notifications"), tray calls on the AWT event thread.
  Failures are logged at WARNING ("Desktop notification {event} for {file}
  failed: ...") and never thrown; a refused tray icon is tried again with
  the next notification. At the end pending notifications get up to 5 s,
  then the D-Bus connection is closed; a notification after that is
  refused (the core logs it).
- Tests: `DesktopNotificationContract` (testkit) runs against the fake,
  the no-op, the D-Bus and the tray adapter. `DBusNotificationsIT` starts
  dbus-java's embedded daemon on a private socket with a recording
  notification server, so nothing pops up; it needs Unix sockets and runs
  in the Linux CI verify job. The real tray is not tested automatically
  (no display in CI): see the checklist.

Manual checklist (start the app, queue a video with desktop events
"found" and "finished", let it upload):

- [ ] Windows 10 and 11: the tray icon (red "S", tooltip "stfu-ok")
      appears with the first notification; "Neues Video in der
      Warteschlange" and "Upload abgeschlossen!" show as system
      notifications; the icon is gone after exit.
- [ ] macOS 14 and 15: the first notification asks for permission; after
      allowing, both notifications show in the Notification Center; the
      icon is in the menu bar.
- [ ] Linux GNOME (Wayland), KDE Plasma 6 and XFCE: both notifications
      show with app name "stfu-ok" for about 10 s; no tray icon; a title
      with `&` or `<` shows as written.
- [ ] Linux without a notification server (for example a bare window
      manager): the log says "Desktop notifications are off: no
      notification server on the session bus: ..."; uploads work.
- [ ] Headless start (`-Djava.awt.headless=true`): the log says "Desktop
      notifications are off: headless JVM"; uploads work.
- [ ] A notification "finished" for an upload whose end action closes the
      app still shows.

## Adding videos by hand

- There is no separate StandardUploader (DEC Q1): the add-videos dialog and
  the queue cover manual uploads. `ManualUploadPort` (CONTROL_QUEUE,
  DEC Q56-Q59):
  - `prepare(account, files)`: each file gets the template of its nearest
    directory of the account (inactive ones too), else the empty default
    template (Q57); files are grouped by directory in order of first
    appearance and sorted by its search order; a draft carries the
    evaluated details, the template's notification settings, the
    directory's move target and a mark when the file is already queued or
    archived (Q59); missing files are reported, not prepared;
  - publish times: one schedule per publishing template for the dialog
    session (all prepare rounds and `applyTemplate`), starting at the
    template's suggestion or the next full hour; the session ends when no
    draft is left (Q58);
  - `applyTemplate(drafts, template)` re-evaluates with the next slot and
    closes the old script session without cleanup;
  - `confirm(drafts with edited details and settings)` queues them in the
    given order (all or nothing, DRAFT_NOT_FOUND), keeps each session for
    the cleanup script, announces them as found, and saves the suggestion
    of each template that gave a confirmed draft a slot;
  - `discard(drafts)` drops them without cleanup and saves nothing.
- Editing a queued video (`QueuePort.editDetails`) also takes its
  notification settings under the same version check; the queue view
  shows them (DEC Q60). Starting uploads: `RunControlPort.startQueue` and
  the job commands of `QueuePort.execute`.

## Playlists

- `PlaylistPort` (DEC Q50): the cached playlists of an account (`Playlist`:
  id, title, publishedAt; READ, in YouTube's order) and a refresh
  (CHANGE_CONFIGURATION) through the outbound `PlaylistSourcePort`
  (`GooglePlaylistSource`, E6a: every page of `playlists.list` with
  `mine=true`, 50 per page; quota, a refused token and other failures are
  told apart, never thrown; contract `PlaylistSourceContract` for it and
  the fake). Only a successful refresh replaces the cached
  list (`PlaylistRepository`, account-scoped, in memory until the database
  adapters); a failure keeps it, is logged and returns
  YOUTUBE_QUOTA_EXCEEDED, ACCOUNT_AUTHORIZATION_REQUIRED or
  PLAYLISTS_NOT_LOADED. A successful channel sign-in refreshes the
  account's playlists (E3); the refresh at start for every account is not
  wired yet.
- The PLAYLIST step runs after the details step and is skipped without a
  playlist id or with an empty one. A playlist changed while the video is
  queued adds it to the new playlist; it stays in the old one (DEC Q51).
  The YouTube adapter inserts a `playlistItems` entry with the video id
  (E6a); YouTube's 409 `videoAlreadyInPlaylist` counts as success and is
  logged at INFO (DEC Q102), other answers map like the other steps
  (quota waits, other 4xx are rejected, server errors are retried).
- Playlist service: since PS8 the playlist can go through the playlist
  service instead (see "Upload step through the playlist service").

## Categories and languages

- `CategoryLanguagePort` (ADD 5, DEC Q106): the cached video categories
  (`VideoCategory`: id, title; in YouTube's order) and languages
  (`VideoLanguage`: id, hl, name; sorted by name with the `Collator` of
  the UI language, like the old app's culture order) of an account (READ),
  and one refresh for each (CHANGE_CONFIGURATION) through the outbound
  `CategoryLanguageSourcePort`. Categories are those of the channel's
  region (`Account.region`, "DE" when unknown), names come in the app's
  UI language (`UI_LANGUAGE` "de" in `UseCaseConfiguration`, DEC Q3).
- Only a successful refresh replaces a cached list
  (`CategoryLanguageRepository`, per account and UI language,
  `JdbcCategoryLanguageRepository` on V4); a failure keeps it, is logged
  and returns YOUTUBE_QUOTA_EXCEEDED, ACCOUNT_AUTHORIZATION_REQUIRED,
  CATEGORIES_NOT_LOADED or LANGUAGES_NOT_LOADED. No hard-coded fallback
  lists (the old app had German ones). Not exported (DEC Q80).
- `GoogleCategoryLanguageSource` (E6c): `videoCategories.list` with
  `regionCode` and `hl`, keeping only `assignable` ones, and
  `i18nLanguages.list` with `hl`, both with the channel's token (the old
  app sent the languages call with an API key only); quota, a refused
  token and other failures are told apart, never thrown; contract
  `CategoryLanguageSourceContract` for it and the fake.
- A successful channel sign-in refreshes the account's categories and
  languages after its playlists (E6c). The refresh at start for every
  account is not wired yet (as for the playlists).

## Taskbar progress

- Outbound `TaskbarProgressPort` (spec/08): `setProgress(0.0..1.0)`,
  `setState(NONE, NORMAL, INDETERMINATE, PAUSED, ERROR)`, `clear()`. The
  platform adapters are described below (E11); the test context uses
  `FakeTaskbarProgress` (@Primary).
- `TaskbarProgressService` follows the events of the local machine (all
  accounts) and the queue:
  - value per batch (DEC Q53): (bytes of the jobs finished in this batch +
    confirmed bytes of the running job) / (finished bytes + sizes of the
    open jobs); open = in the queue, not skipped, not ERROR or CANCELED; a
    job whose video step is done counts fully; sizes from the resume data,
    else the file;
  - state by priority (DEC Q54): ERROR while an entry is in error; PAUSED
    while the run is stopped (it starts stopped) or nothing runs and a job
    waits (paused, broke, quota); INDETERMINATE while a job runs before
    its first progress; NORMAL otherwise; cleared when nothing open and no
    error is left, which also starts a new batch;
  - at most 4 value updates per second, the latest held-back value follows;
    states and clearing go out at once; unchanged values are not resent
    (DEC Q55). A throwing adapter is logged and never reaches the core.
- Deliberate differences to the old app (average of the started jobs,
  always "normal", a full bar when idle, never cleared): see DEC Q53-Q54.

### Taskbar adapters (`stfu-ok-adapter-desktop`, step E11)

- Verified in the JDK 25 source (jdk25u), not assumed: `java.awt.Taskbar`
  on Windows has window-level progress value and state (a window without
  native peer is ignored); on macOS only the app's dock progress value, no
  states; on Linux it works only when `XDG_CURRENT_DESKTOP` is exactly
  `Unity` and libunity loads, so not on KDE Plasma or GNOME.
- `TaskbarChoice.choose` once at startup (DEC G5), logged: a run mode other
  than DESKTOP or a headless JVM gives no-op without touching AWT or the
  bus; Windows always takes the window progress without asking AWT (AC2b
  P5), macOS needs `PROGRESS_VALUE`, Linux a session bus; else no-op.
  `SystemTaskbarProgress` is the bean; the app calls `attach(title)` with
  the title of the shown main window.
- Windows (`WindowsTaskbarProgress`, DEC G2, step AC2b): no java.awt, so it
  works for a Swing frame and a JavaFX Stage alike. `NativeWindowsTaskbar`
  calls the Windows taskbar interface (ITaskbarList3: SetProgressValue,
  SetProgressState) through the FFM API (`Win32`), on the bean's single
  `taskbar-progress` thread, which starts COM there at the first call and
  ends it at `close`. `NativeWindowFinder` finds the window once when it is
  shown: the visible top-level window of this process with that title
  (FindWindowExW, GetWindowThreadProcessId, IsWindowVisible); without one
  nothing is shown, logged once. Tested on real native windows by
  `WindowsTaskbarIT` and `WindowsTaskbarContractIT` (Windows only, a step
  of the Windows CI job). NONE and clear give OFF, the other states map 1:1; a value is sent only
  while the bar is normal, paused or error (Windows turns a hidden or
  indeterminate bar normal when it gets a value), and again when it
  becomes one of them; before `attach` the last value and state are kept.
- macOS (`MacTaskbarProgress`, DEC G3): dock value in percent, NONE and
  clear give -1 (hidden), the other states keep the value. JDK-8300037
  (open, P4, "tbd", read 2026-12-13): the dock bar does not appear in an
  app started by the jpackage launcher; the workaround from its comments
  (set the icon to itself) runs once before the first value. To be
  checked in the packaged build (G3).
- Linux (`UnityTaskbarProgress`, `LauncherSession`, DEC G4): own signal
  `com.canonical.Unity.LauncherEntry.Update(s app_uri, a{sv})` from
  `/ink/stroh/stfuok/launcher` on an own session bus connection (dbus-java
  5.2.2, already in the app); verified in plasma-desktop's task manager
  (smartlauncherbackend: any sender and path, `application://` prefix,
  the .desktop file must be installed; `progress`, `progress-visible`,
  `urgent`). `app_uri` is `application://` plus `stfuok.taskbar.desktop-file`
  (default `stfu-ok.desktop`, installed by G2). NONE and clear hide the
  value and end "urgent"; ERROR sets "urgent"; indeterminate and paused
  show the current value. The spec's "LauncherAPI" is the old name; the
  signal's interface is `LauncherEntry`.
- Never throws (DEC G6): values clamped to 0..1, NaN as 0; a failing call
  is logged at WARNING once until a call works again. Tests:
  `TaskbarProgressContract` (testkit) on every adapter, the no-op and the
  app's no-op path, with the feature missing or failing; unit tests per
  adapter with fakes; `LauncherEntryIT` and `SystemTaskbarProgressIT` on an
  embedded D-Bus daemon (nothing reaches the desktop). Seen on Linux only;
  the AWT paths have no automated test with a real taskbar.

Manual checklist (packaged build, DEC G8; queue two videos of a few hundred
MB, start the run, then pause, resume, let one fail by deleting its file,
and let the rest finish):

| System | Expected |
|---|---|
| Windows 10/11 | taskbar button: green bar growing; indeterminate before the first bytes; yellow when paused; red with an error; gone when done |
| macOS (app from jpackage) | dock icon bar growing; stays at its value when paused or failed; gone when done (JDK-8300037 workaround works) |
| macOS (`java -jar`) | same as above |
| KDE Plasma | task manager entry: bar growing; highlighted (urgent) with an error; gone when done; the window groups with the launcher (`StartupWMClass` in the .desktop file) |
| GNOME with Ubuntu Dock or Dash to Dock | dock icon bar growing and gone when done; urgent with an error |
| GNOME without a dock extension | nothing on the taskbar, no error in the log; the in-window progress shows the upload |
| Any system, headless or CLI mode | log line "Taskbar progress is off", no AWT window, no bus connection |

## Updater (Automatic Update)

- `UpdatePort` (ADD 10, DEC Q10, Q61-Q66, Q122-Q131, J1-J8, SC14). The core
  decides; the adapters are in `stfu-ok-adapter-updater` (below).
- `check` (READ): offers the highest release above the installed version
  (`stfuok.version`, the Maven project version filled into
  `application.yaml`). Versions follow Semantic Versioning with an
  optional "v"; drafts and tags that are no version are skipped (logged);
  pre-releases only with the opt-in. A failed or throwing release source
  is logged and offers nothing. Only the notes of the offered release are
  fetched; notes that cannot be fetched are left out and logged (J2). An
  offer is logged ("Update {v} available"), which is all headless modes do
  (Q63). A release that can only be linked to has `installable = false`
  and a `link`.
- `install` (CHANGE_CONFIGURATION), only for the current offer
  (`NO_UPDATE`, `UPDATE_NOT_INSTALLABLE`), answers `DOWNLOADING` at once
  (J1): download and verification run on the Updater's thread and report on
  the core executor, so the core thread never waits. The outcome is an
  event: `UPDATE_HANDED_OVER` (the app must exit), `UPDATE_PENDING`
  (verified, waits for the run's end) or `UPDATE_FAILED` with the code
  `UPDATE_DOWNLOAD_FAILED`, `UPDATE_VERIFICATION_FAILED` (the download is
  discarded) or `UPDATE_INSTALL_FAILED` (a throwing adapter too). Calling
  `install` again is "try again" (Q66); during a download it starts
  nothing new.
- While a run is active, `install` without timing gives `UPLOADS_RUNNING`
  so the UI can ask (Q62): `NOW` stops the run once the update is
  verified, then hands over; `AFTER_UPLOADS` (and any install during which
  uploads started) waits for the run's end; `cancelPendingInstall` drops
  it. A failed update never stops the run.
- `releaseNotesAtStart` (once per start): the installed version's notes
  while "show at next start" is on (default, as in the old app) or once
  after an update (the last started version is stored, Q65);
  `releaseNotes` at any time; `options` / `changeOptions` for both
  settings.

### Updater adapters (`stfu-ok-adapter-updater`, step E13a)

- `GitHubReleaseSource` (Q126, J4): `GET
  https://api.github.com/repos/{stfuok.updater.repository}/releases?per_page=30`
  (default `strohitv/stfu-ok`), never signed in, User-Agent
  `stfu-ok-updater`, the JDK HttpClient with the system proxy and the
  Q99 timeouts (`stfuok.google.connect-timeout`, `read-timeout`). 403/429
  (rate limit), other errors, unreadable JSON and no connection are a
  failed check. The check runs on the calling thread (at start).
- Release assets (Q125, Q131): `stfu-ok-<version>-<os>-<arch>.<ext>` with
  os `windows` (`.msi`), `macos` (`.zip` of `stfu-ok.app`), `linux`
  (`.deb` and `.rpm`), arch `x64` or `aarch64`; `SHA256SUMS` (output of
  `sha256sum`) and `SHA256SUMS.sig`; notes `release-notes-<lang>.md`
  (Markdown, DEC Q397; each with its file on GitHub at the release's tag as its
  page; the release body is ignored). Installable only on Windows and macOS,
  with the asset and both checksum files, from the packaged launcher
  (`jpackage.app-path`, J3) and with a built-in public key (Q124); Linux
  links to the `.deb` or `.rpm` that fits `/etc/os-release` (else the
  release page); everything else links to the release page.
- `HttpUpdateDownloader` (Q129, J8): into `updates` in the app data folder
  (beside `stfu-ok.db`) under the asset name, through a `.part` file; one at
  a time; downloads older than 7 days are deleted at start. No total time
  limit for a download.
- `Ed25519UpdateVerifier` (Q123): the JDK's Ed25519 checks the Base64
  signature over `SHA256SUMS` with the built-in key, then the file's
  SHA-256 against its line (also `*name`). Without a key nothing is
  verified.
- `HelperUpdateInstaller` (Q127, Q128, Q130, J6, J7) writes the helper to
  `updates` and starts it detached; the app must exit then. Both helpers
  wait for the app's process id, start the app again (new or old version)
  and log to `logs/updater-<UTC time>.log`:
  - Windows `update-windows.ps1`: `msiexec /i <msi> /passive /norestart`
    (per-user install, msiexec rolls back by itself; 0 or 3010 is
    success).
  - macOS `update-macos.sh`: keeps `stfu-ok.app.old`, `ditto -x -k`,
    removes the quarantine attribute, `open -n`; any failure restores the
    backup; a folder the user cannot write to keeps the old version and
    says to update by hand. Signing and notarization are G3.
- `ResourceReleaseNotes` (J5, DEC Q397): `release-notes/release-notes-<lang>.md`
  from the app's resources (`stfu-ok-app/src/main/resources/release-notes/`, none
  yet: the owner writes them), else the German ones; their page is that file
  on GitHub at `v<version>`, at `main` for a `-SNAPSHOT` build
  (`InstalledNotesPages`).
- Tests: `GitHubReleaseSourceIT` and `HttpUpdateDownloaderIT` against a
  local HTTP server; `Ed25519UpdateVerifierTest` with a key pair made in the
  test; `HelperUpdateInstallerTest` with a fake starter;
  `MacHelperScriptIT` runs the shell helper on a fake bundle (real `ditto`
  on macOS, an `unzip` stand-in on Linux; seen on Linux);
  `WindowsHelperScriptIT` runs the PowerShell helper with `.cmd` stand-ins
  for msiexec and the app (Windows only, through a pom profile; CI, not
  seen yet). The whole update in packaged builds is step E13b.

Release key and signing (Q123, Q124; the owner, once):

```bash
openssl genpkey -algorithm ed25519 -out stfu-ok-release.key
```

```bash
openssl pkey -in stfu-ok-release.key -pubout -out stfu-ok-adapter-updater/src/main/resources/ink/stroh/stfuok/adapter/updater/release-public-key.pem
```

Commit only `release-public-key.pem`; store `stfu-ok-release.key` as the
GitHub Actions secret the release workflow (G5) uses, never in the
repository. Per release, next to the assets:

```bash
sha256sum stfu-ok-* > SHA256SUMS
```

```bash
openssl pkeyutl -sign -inkey stfu-ok-release.key -rawin -in SHA256SUMS | base64 -w0 > SHA256SUMS.sig
```

Manual checklist for E13b (packaged builds, a test release above the
installed version):

| System | Expected |
|---|---|
| Windows (per-user .msi) | offer with notes; install closes the app, msiexec shows its passive progress, the new version starts and shows the notes once; `logs/updater-*.log` ends with "updated" |
| Windows, broken signature | "verification failed", the download is gone from `updates`, the app keeps running |
| macOS (.app from the zip) | the app closes, the new bundle starts with the notes, no `stfu-ok.app.old` left; Gatekeeper does not block it |
| macOS, bundle in a folder without write access | the old version starts again; the log says to update by hand |
| Linux (.deb or .rpm) | the offer links to the package of the system; nothing is downloaded |
| Uploads running | the question appears; "after the uploads" installs when the run ends, "now" stops the run first |
| Run scripts or IDE | every release is only a link |

## Run control

- `RunControlPort` (start, stop, finish-then-stop, cancel end action:
  CONTROL_QUEUE; programs, start times, status: READ) is served by
  `RunControlService` (ADD 8, analysis/05 1.1, 3.1-3.3, DEC Q47).
- Start the queue only, or the AutoUploader over the active directories of
  every account (minus "not this time"; NO_ACTIVE_DIRECTORY without one)
  with the start-times choices of C11. Stop interrupts the running and
  waiting jobs and runs no end action. Finish-then-stop stops the watching
  at once, lets the job in the slot finish (with its post-upload actions)
  and then stops; no end action (Q47e).
- End (SC18, one rule for both kinds of run): after the initial scan, when
  no job waits or runs (NOT_STARTED and INTERRUPTED unless skipped,
  RUNNING, BROKE, QUOTA_REACHED) and the chosen programs have ended. Failed,
  cancelled and paused jobs do not hold it (Q47c). A succeeded job ends
  the run only with its QUEUE_ENTRY_COMPLETED event. The end action is per
  run, default nothing (Q47d): close the program at once, or shut down
  after 60 s announced by END_ACTION_PENDING and cancellable (Q47b). A
  failure of `EndActionPort` is logged.
- Wait for programs: `ProcessWatcherPort` by process id (Q14); the list is
  sorted by name; a program that has ended counts as ended, a restarted one
  has a new id. `RUN_STATE_CHANGED` follows every state change.
- Start times (Q47g): per active directory whether its template schedules,
  its slots, and the prefilled start (future suggestion, else the next full
  hour). The OS adapters are described below (E12); the test context uses
  fakes (@Primary).

### End actions and process watcher (`stfu-ok-adapter-system`, step E12)

- `SystemEndActions` (DEC H2, H6): "nothing" does nothing; "close the
  program" runs `ApplicationExit` on its own thread `stfu-ok-exit` (close the
  Spring context, then exit the JVM with its code) and returns at once, as
  the context closing waits for the core executor; "shut down" uses the
  `Shutdown` that `ShutdownChoice` picks once at startup (logged). Nothing
  ever throws; failures come back as Failed and the core logs them.
- Shutdown without elevated rights, the app's 60 s wait came first (Q47b):
  - Windows (H3): `%SystemRoot%\System32\shutdown.exe /s /t 0`. Standard
    users hold the shutdown privilege on a desktop. No `/f`: programs with
    unsaved work can refuse (the old `-t 60` implied `/f`).
  - macOS (H4): `osascript -e 'tell application "System Events" to shut
    down'`. macOS asks once whether stfu-ok may control System Events
    (Automation); refused gives exit 1 with error -1743 (Failed). The
    packaged app needs `NSAppleEventsUsageDescription` in its Info.plist
    (G3).
  - Linux (H5): systemd-logind on the system bus. `CanPowerOff` first; only
    "yes" calls `PowerOff(false)`, which never shows a password prompt;
    "challenge" (for example another user logged in), "no", "na" give
    Failed. On this machine (openSUSE Tumbleweed, KDE) logind answers
    "yes". No logind or no system bus at startup: shutdown is not
    supported, like another OS or a missing program (H6).
- `ProcessHandleWatcher` (H7) on `ProcessHandle`: lists the processes of the
  current user whose command the app can read, without the app (Windows
  "DOMAIN\user" matches the user after the backslash, ignoring case);
  name = file name of the command, description = its full path (the JDK
  has no Windows file description, deliberate difference). `watch` gives
  AlreadyEnded for a gone process, else reports the end once through the
  core executor, never after cancel.
- Tests: `ProcessWatcherContract` (testkit) with a real child program (a
  one-line Java source run by the JDK launcher until its input closes) in
  `ProcessHandleWatcherIT`; `EndActionContract` on `SystemEndActions` with
  fakes; `CommandShutdownTest` (exact commands, exit codes, a program that
  cannot start) and `ProcessCommandRunnerIT` (the JDK launcher as harmless
  program); `LogindShutdownIT` on an embedded D-Bus daemon with a fake
  login manager; `LogindSystemBusIT` only asks the real logind
  `CanPowerOff` (no system bus elsewhere). No test ever shuts down. CI runs
  the process watcher ITs on Windows and macOS (not seen yet).

### Command line and script end actions (step E12b, owner request)

- Two more end actions (DEC Q114-Q121, I1-I8): `RUN_COMMAND` and
  `RUN_SCRIPT`. The end action is still chosen per run (Q47d); the command
  line, the script path and for each "close the app when it starts" are
  stored settings (`EndActionSettings`, edited in the settings view, F).
  They are read and checked when the run starts and used at its end: an
  empty command line gives `END_COMMAND_MISSING`, a script path that is no
  existing file `END_SCRIPT_MISSING`, and the run does not start (German
  texts with the UI bundle, F).
- `EndCommandRunner` (stfu-ok-adapter-system) starts in the user's home folder
  with empty input and does not wait: a command line through `cmd.exe /c`
  (Windows) or `/bin/sh -c`; a script on Windows `.bat`/`.cmd` through
  `cmd.exe /c`, `.ps1` through `powershell.exe -NoProfile -ExecutionPolicy
  Bypass -File`, other types fail; on macOS and Linux an executable file
  directly, any other through `/bin/sh`. A script gone by the end fails
  (logged). When it ends, the exit code and the last 20 output lines are
  logged (INFO for 0, else WARNING). The command line text is never logged
  (it may hold a password); a script is named by its path.
- "Close the app when it starts": the output goes to
  `end-action-<UTC time>.log` in the app's `logs` folder (name logged), then
  the app closes like "close the program"; the command keeps running. A
  failed start keeps the app open.
- Tests: core rules in `RunControlServiceTest`; settings contract on the
  fake, SQLite and PostgreSQL; `EndCommandLinesTest` (commands per OS);
  `EndCommandRunnerIT` on real processes (exit codes, last 20 lines, home
  folder, scripts of the OS, gone script, log file; Windows and macOS in
  CI, not seen yet); `SystemEndActionsTest` (closing after the start, not
  after a failed start).

Manual checklist (packaged build; save your work first; choose the end
action, queue a short video, start):

| System | Expected |
|---|---|
| Windows 10/11, standard user | 60 s announced, then Windows shuts down; with an unsaved Notepad file Windows asks and the shutdown can be cancelled |
| macOS, first time | macOS asks to let stfu-ok control System Events; allowed: shuts down; refused: log line "End action SHUT_DOWN failed ... -1743", the Mac stays on |
| KDE Plasma or GNOME, single user | shuts down without a password prompt |
| Linux with a second user logged in | log line "logind does not allow powering off: challenge", no prompt, stays on |
| Any system, "close the program" | the app closes cleanly (no database backup or lock left behind) |
| Any system, wait for programs | pick a running editor; the end action waits until it is closed |
| Any system, run command line | stored command, for example writing a file in the home folder; it runs at the end, the log shows exit code and output; the app stays open |
| Any system, run script, close the app | the app closes right after the start; the script keeps running (for example one that waits 30 s, then writes a file) and its output is in `logs/end-action-<UTC time>.log` |
| Windows | `.bat` and `.ps1` scripts run; a `.txt` path is refused at the end with a log line |

## Desktop UI (`stfu-ok-adapter-ui`, step F1)

The UI is one inbound adapter (spec/04, DEC Q132-Q138). It depends on the
core's inbound ports only; `stfu-ok-app` wires it (`UiConfiguration`).

- Host (AC2c, DEC Q353 b): `StageHostFrame` is a JavaFX Stage, so screen
  readers reach the main window (a JFXPanel in a Swing JFrame hid it from
  them). It starts JavaFX itself (`FxStart` in stfu-ok-ui-keys: startup, or
  runLater when JavaFX runs) with implicit exit off, so hiding the window
  keeps the app running. It starts maximized; not maximized it has
  `initialBounds` (1024 x 720, limited to the usable screen area,
  centered). `MainWindow` takes its title from the bundle and shows the
  view `main`. The window is a seam (`HostFrame`), so its logic is unit
  tested without a display. The shown window's title goes to the taskbar
  progress once (`attach(title)`, AC2b). `MainShell` (tray, closing) works
  on the JavaFX thread; the close hint and question are JavaFX dialogs
  (`CloseDialogs`, on `Questions.choice` of stfu-ok-ui-keys). The architecture
  rule `noSwing` keeps `javax.swing` and `javafx.embed.swing` out of every
  production class; AWT stays for the tray and the macOS Dock.
- Start and close: in run mode `DESKTOP` the main window opens when the
  context is ready (`DesktopUiStart`), unless `stfuok.ui.enabled` is false
  (the ITs of `stfu-ok-app` set it false). Closing the window closes the app
  through `ApplicationExit`, on its own thread, never on the JavaFX thread
  (closing waits for the context, and adapters still use the JavaFX thread
  then). Window size and position are not stored yet.
- Views: every window or view is `src/main/resources/ui/<name>.fxml` with
  a Kotlin controller named in `fx:controller` (Scene Builder compatible).
  `FxmlViews` loads them only on the JavaFX thread, with the UI bundle for
  `%key` texts and `SpringControllers` as controller factory: controllers
  are prototype beans (a new one per loaded view) that get inbound ports
  injected. Reusable parts will be `fx:root` components (F2).
- Threads: core events arrive on the core executor, adapter callbacks on
  their own threads. The UI applies them to its view models only through
  `FxExecutor` (`Platform.runLater`), so JavaFX objects are touched only on
  the JavaFX thread. Use case calls that may block will run on a worker and
  hand their result back the same way (F2 and later).

### Texts and languages

- One UI bundle `i18n/messages` (UTF-8). `messages.properties` is German
  and the base. Keys are `<view>.<element>`; `error.<code>` for the core's
  `ErrorCode` message keys (with their parameters as comments).
- Fallback: `UiMessages` loads the bundle with
  `ResourceBundle.Control.getNoFallbackControl(FORMAT_PROPERTIES)`. Without
  it, ResourceBundle tries the JVM's default locale before the base, so an
  English system would get an English file even when German is chosen. Now
  the chosen language gets its own file if it has one, otherwise the base.
- Every text goes through `MessageFormat` in the UI's locale: placeholders
  `{0}` can be reordered by translators, numbers and dates are formatted
  for the language, plurals use `{0,choice,...}`. A single quote is
  written `''`.
- The core never produces text; it gives keys with parameters
  (`Message`), which `UiMessages.text(message)` translates.
- Locale: one `UiLanguage` bean, `de` for now (DEC Q3, Q137); it also
  gives the language of the YouTube categories. Storing the user's choice
  and a language selection come with a second language (F3). A change
  needs a restart.
- Live switching later would need: a property for the current bundle
  that controllers and components bind their texts to (instead of `%key`
  resolved once at load), or reloading the open views when the language
  changes; texts already formatted into view models re-created; and the
  other adapters' bundles (desktop, mail, youtube, persistence, which use
  a fixed German locale today, DEC Q136) moved to the same `UiLanguage`.
- Quality checks: `I18nQualityTest` (stfu-ok-app) reads the sources of all
  modules: every core message key and every `%key` of an FXML view is in
  `messages.properties`; FXML text attributes (`text`, `promptText`,
  `title`, ...) are keys; keys written in a module's code are in its own
  bundles (keys built at run time are not seen); a language file has
  exactly the keys of its base. `ViewsInPseudoLocaleTest` loads every view
  with a pseudo-locale bundle that marks each text as `[[text]]` and fails
  on any unmarked text.

### How to add a language

1. Copy `stfu-ok-adapter-ui/src/main/resources/i18n/messages.properties` to
   `messages_<lang>.properties` (for example `messages_en.properties`),
   UTF-8, and translate the values; keep the keys, the `{0}` placeholders
   and `''` for a quote.
2. Do the same for the other bundles under `i18n/` (desktop, mail,
   youtube, persistence) once they follow the UI language (DEC Q136).
3. Run `mvn test`: `I18nQualityTest` fails on missing or extra keys.
4. Until the language selection exists (F3), it can be tried by changing
   the `uiLanguage` bean in `UiConfiguration`.
5. Packaging: the jlink runtime must contain `jdk.localedata` (G1-G3).

### Tests

The unit tests of `stfu-ok-adapter-ui` run JavaFX on its headless platform
(`glass.platform=headless`, set for Surefire), so they need no display.
`StageHostIT` opens the real window and needs a display: on Linux CI it
runs under `xvfb-run`, Windows and macOS runners have a desktop. Seen on
this Linux machine (KDE Plasma, Wayland): StageHostIT green (AC2c).

### Upload queue view (step F2)

The main window's tab "Warteschlange" shows the upload queue (analysis/02
C1, C2; DEC Q139-Q144, M1-M4). How the parts fit into the hexagon:

- Core (inbound port `QueuePort`): `list`, `entry` (one entry, for a
  reload), `thumbnail` (PNG preview by entry id through the outbound
  `ThumbnailPreviewPort`, so no client names a file), `execute`,
  `remove`. `QueueEntryView` carries the `commands` the entry accepts
  now, its `error` and, while BROKE or QUOTA_REACHED, `retryAt` (stored,
  migration V5). The upload routine announces each step with the event
  `UPLOAD_STEP_STARTED`.
- `QueueListModel` (UI adapter): subscribes to the events, then reads all
  pages (500 each), then follows QUEUE_ENTRY_ADDED / CHANGED (read the
  entry again) / REMOVED, UPLOAD_STEP_STARTED and UPLOAD_PROGRESS (at most
  four per second and entry). Port calls run on the core executor, list
  and view model changes on the JavaFX thread. Menu actions send the
  shown version; a refusal reads the entry again and is shown in a dialog.
  Thumbnails are loaded when a cell shows the item, 128 x 72, kept for
  the newest 200 entry/path pairs. The items are kept sorted by the
  entries' `position` (step F2b); "Nach oben schieben" is offered on
  every item but the first, "Nach unten schieben" on every item but the
  last, and both call `QueuePort.move`.
- `UploadItemPresenter` turns entries and events into
  `UploadItemViewModel` (plain JavaFX properties: title, status, second
  line, progress, thumbnail, actions, skip state, state style class).
  The time left uses the rate between the first and the latest progress,
  so a resumed upload is not counted from zero. The wait of a BROKE job
  is computed when its state is shown; it does not count down.
- `UploadItem` (fx:root component, `ui/components/upload-item.fxml`) shows
  one view model and knows no domain types; `UploadItemCell` reuses one
  per ListView cell and rebinds it in `updateItem`. FXML and Scene Builder
  create it without arguments; it then takes `UiBundle.current`, which
  the app sets from its one UI language.
- `QueueController` (Spring prototype) connects the ListView, the cells
  and the list model; it stops following the events when its view leaves
  the scene. State colors are in `upload-item.css` (DEC M4).

### Account views (step F3a)

The main window got a menu bar and a status bar, and there is a sign-in
dialog (analysis/02 W1, W2; DEC Q145-Q148, O1-O7). No core change: it
uses `AccountPort` and the account events.

- Menu: "Datei" > "Beenden" (closes the app like closing the window);
  "Verwalten" > "Youtube-Account" > "Anmelden mit Google" / "Verbindung
  lösen" and "Verwalten" > "Mailversand" > "Anmelden mit Google" /
  "Abmelden". "Einstellungen..." came with F3b, the other menus come with
  their steps.
- `AccountModel` subscribes, reads `accounts()`, and reads again on
  ACCOUNT_SIGNED_IN / _OUT and MAIL_SIGNED_IN / _OUT. It gives the status
  bar "Youtube:" with the channel title as a link to
  https://www.youtube.com/channel/<id> ("nicht angemeldet" without one,
  "<title> (Anmeldung erforderlich)" for a stored channel without a token)
  and "Mailversand: <address>", and enables the menu entries as the old
  app did. Signing out shows the old "Verbindung getrennt!" information.
- `SignInDialogs` opens `sign-in.fxml` as a window-modal Stage once
  `startSignIn` returned the address: the old explanation, the address,
  "Im Browser öffnen", and "Adresse aus dem Browser einfügen" with
  "Übernehmen" (`finishSignIn`, DEC Q4). `SignInModel` closes the dialog on
  the success event of its kind (with the old "Account verbunden!"
  information) or on SIGN_IN_FAILED (German error in a warning dialog);
  "Abbrechen" or closing the window cancels the sign-in once.
- `SystemBrowser` opens addresses through `java.awt.Desktop` on a virtual
  thread; if that fails, the dialog asks to copy the address.

### Settings dialog (step F3b)

"Datei" > "Einstellungen..." opens the dialog "Einstellungen" (DEC
Q149-Q151, P1-P7).

- BUG5b (DEC Q377, docs/test-lists/BUG5.md P4-P9): the groups below are sections
  of `SettingsPages` (an fx:root component in stfu-ok-ui-keys, also used by the
  control program's settings): their headings in a list on the left, the chosen
  section's page on the right in its own ScrollPane, "Speichern" and
  "Abbrechen" below, always in view (Reflow leaves such a window alone). The
  list has the focus when the dialog opens; the arrow keys show a page at once,
  Strg+Bild ab / Strg+Bild auf the next / previous one from anywhere. A button's
  key (Strg+O, Strg+T) works on the page that holds it, as on a tab (DEC Q337 a).
  A refused value (INVALID_SETTING, a refused Legacy C# folder) shows its page
  with the field focused, then the message (`SettingsModel.onRefusedField`).

- Core: the inbound `SettingsPort` with `settings` (READ) and
  `saveSettings` (CHANGE_CONFIGURATION). It covers the polling interval,
  the safety rescan interval (null = off), the stability period, the
  ignored files and the "made for kids" default of new templates
  (`TemplateSettings`, used by the template editor in F5). The miss values
  of Q16 are not in it and keep their stored values. A value below its
  minimum (2 s, 1 min, 1 s) gives `INVALID_SETTING` with the field name and
  the minimum in seconds, and nothing is saved.
- The AutoUploader reads the stored settings when a run starts; a save
  during a run counts from the next start. "Alle Videos als hochgeladen
  markieren" uses the ignore list stored at the call.
- UI: `SettingsDialogs` opens `settings.fxml` as a window-modal Stage once
  `SettingsModel` has read the settings. Groups "Ordnerüberwachung"
  (spinners in seconds or minutes starting at the domain minimums, the
  rescan switch, the ignore list) and "Templates" (the "made for kids"
  default). "Speichern" saves and closes, or shows the German error and
  stays open (the field's German name in `INVALID_SETTING`); "Abbrechen"
  saves nothing. A failed read shows the error instead of the dialog.

### Speed limit row (step F3c)

Under the queue list the tab "Warteschlange" has the old app's row
"Uploadgeschwindigkeit pro Job limitieren auf: [n] [kByte/s|MByte/s|
GByte/s|TByte/s]" (DEC Q152, S1-S4). No core change: it uses
`BandwidthLimitPort`.

- `speed-limit.fxml` is included in `queue.fxml`; `SpeedLimitController`
  (Spring prototype) binds checkbox, number (1..99999) and unit to
  `SpeedLimitModel`. Number and unit stay usable while the checkbox is off.
- `SpeedLimitModel` reads the limit once when the view loads (no event)
  and sets it at once on every change, on the core executor; the running
  upload gets it at once (Q38). The units are decimal (factor 1000). A
  limit shows in the largest unit giving a whole number 1..99999, else in
  kByte/s rounded up; the start is off, 1 MByte/s. A refusal shows the
  German error and the row shows the current limit again.
- A typed number counts on Enter or when the field loses the focus; text
  that is no number goes back to the shown value.

### Paths view (step F4)

The AutoUploader's directories of the connected channel (DEC Q154-Q165,
T1-T8): a read-only tab "Zu überwachende Pfade" and the dialog "Pfade
bearbeiten" from "Verwalten" > "Pfade..." (only with a connected channel).

- Core: `WatchPathPort` adds `update`, `remove`, `removeAll` and `move`
  (CHANGE_CONFIGURATION, no version) besides `add` and `list`; events
  WATCH_PATH_ADDED, WATCH_PATH_CHANGED, WATCH_PATH_REMOVED. Add and update
  refuse a blank or relative directory (WATCH_PATH_INVALID, by
  `PathRules.isAbsolute`), a directory the account already watches under
  the OS case rule (WATCH_PATH_DUPLICATE), a template that is not the
  account's (TEMPLATE_NOT_FOUND) and "move after upload" without an
  absolute target (MOVE_TARGET_MISSING). The existence of a directory is
  not checked (an unavailable one is handled at run time).
- The order is stored (`position`); "↑" / "↓" swap with the neighbour of
  the same account (WATCH_PATH_AT_START / _AT_END); the list, the run and
  the template selection follow it.
- A path may use the empty default template (`template_id` NULL, the core
  keeps TemplateId 0); "+" adds a directory with it. `TemplatePort.list`
  gives id and name of the account's templates for the template choice.
- Last detected file: when the AutoUploader queues a file, the directory
  whose scan or event found it stores the file and the time and announces
  WATCH_PATH_CHANGED. It is shown in the tab, kept across restarts and not
  exported. Changes to the directories count from the next run start; the
  dialog says so while the AutoUploader runs.
- Migrations 7 (position), 8 (nullable template; SQLite rebuilds the
  table) and 9 (last detected file), for SQLite and PostgreSQL.
- UI: `PathListModel` and `PathsController` (tab, `WatchPathItem`
  components with mode and last file, read again on path, mode, run and
  account events); `PathEditModel`, `PathsDialogController` and
  `PathsDialogs` (dialog; the directory chooser is the seam
  `Directories`). The German texts of the old dialog are reused; new
  texts (mode texts, last file, run notice, the question before "x",
  error texts) are for review.

### Templates window and script editor (step F5)

"Verwalten" > "Templates..." (only with a connected channel) opens
"Templates bearbeiten" like the old W6 (DEC Q166-Q180): the list with "+"
"↑" "↓" "-" "x" "⁂", the name, "Speichern" / "Verwerfen", "Expertenmodus
anzeigen" and the tabs "Allgemein" (with the old length counters),
"Veröffentlichung" (F6), "Sonstiges", "Playlists" (F7), "Videos planen",
"Benachrichtigungen" (F7) and, in expert mode, "Kotlin-Scripting". Unsaved changes ask before switching template or closing.

- Core: `TemplatePort` has `template`, `create` (defaults and the stored
  "made for kids" default), `update` (CHANGE_CONFIGURATION; not scripts,
  JARs or the next upload suggestion), `updateScripts` (EDIT_SCRIPTS),
  `duplicate` ("<name> (Kopie)"), `move`, `remove`, `removeAll`; events
  TEMPLATE_ADDED, TEMPLATE_CHANGED, TEMPLATE_REMOVED. Saving refuses
  unclosed placeholders like the old app (INVALID_TEMPLATE with the
  fields); code is not compiled.
- Recycle bin (owner request, Q168, Q175-Q180): removing only marks a
  template with `removed_at`; every reference stays. Lists and choices
  leave binned templates out; selection, publish times, start times and
  the add-videos dialog treat them like the empty default template; queued
  videos keep their scripts; the paths views show "<name> (im
  Papierkorb)"; the export writes `removedAt`. Restoring and final
  deletion come with F14.
- Storage: migrations 10 (template order) and 11 (`removed_at`) for SQLite
  and PostgreSQL; `TemplateRepository` got `update`, `swapOrder` and
  `saveRemovedAt`.
- Planned videos (Q170): the fields are the simple placeholders of title,
  description, tags and thumbnail path; opening the tab drops values of
  unused fields; a field only in the description is multi-line.
- Script editor (DEC Q12, QL16, Q172): `ScriptArea`, a RichTextFX 0.11.7
  `CodeArea` with line numbers and `KotlinHighlighting` (regex: comments,
  strings, keywords, numbers; `script-editor.css`). Checked in F5:
  RichTextFX, flowless, undofx, wellbehavedfx and reactfx are BSD
  2-Clause; they run on the class path with JavaFX 27 (the UI tests run
  them headless); the jlink image holds only JDK modules, so their
  (partly missing) module names do not matter. New templates get German
  comment headers in both scripts and the JAR list (Q39f). The JAR list
  is one path per line ("//" lines ignored) with "JAR hinzufügen...".
  The reference tabs are German bundle texts (Q174).

### Scheduling views (step F6)

DEC Q181-Q188, ADD section 2.

- Tab "Veröffentlichung" of the templates window (old W6): "Sichtbarkeit"
  moved here from "Sonstiges" (Q183); "Video geplant veröffentlichen" only
  for "Privat" (another value unticks it); the group
  "Veröffentlichungszeiten" only while it is ticked: a table (Wochentag,
  "18:00 Uhr", "n Tage", multiple selection) with "↑" "↓" "+1" "-1" "+7"
  "-7" "-" "x" as in the old window (days never below 0, "↑"/"↓" move each
  selected time past an unselected neighbour), "Wochentag" ("Täglich" adds
  Monday to Sunday), "Zeit", "Hinzufügen", and "Veröffentlichungsdatum
  nächstes Video". "Speichern" sends "publish at" and the times with
  `update`, then a changed date with the new
  `TemplatePort.setNextUploadSuggestion` (CHANGE_CONFIGURATION, null clears,
  TEMPLATE_CHANGED, binned templates refused; Q182).
- `DateTimeField` (Q184): an fx:root component in
  `ink.stroh.stfuok.adapter.ui.components`, a `DatePicker` plus hour and
  minute spinners; empty means no value.
- Start-times dialog "Veröffentlichungsstartzeiten wählen" (old W9 and C5,
  Q185-Q187): `StartTimesDialogs.open(owner) { choices -> ... }` reads
  `RunControlPort.startTimes` (rows now carry the account id) and shows the
  global block, then one `StartTimeSettings` block per active path of every
  account (with the channel title when several accounts have rows). The old
  checkbox rules apply ("nicht überwachen" clears and locks the rest,
  "privat" clears the start date and slot; on the global block unticking the
  start date ticks "privat" and back). "Start" gives `StartChoices`
  (ignored paths, options of each path that was set, the global values as
  defaults; a global "nicht überwachen" ignores every path left unset,
  Q186); "Abbrechen" gives nothing. F9 adds the start button that opens it
  and passes the choices with end action and programs to
  `startAutoUploader`.
- Deliberate differences: the start-slot entries name the weekday in German
  ("0: Montag 18:00 +0"; the old app showed .NET's English names); the date
  field can be empty, which clears the suggestion; the global block's
  title reads "eingestellten" (the old text had the typo
  "eingestellen").
- German texts for review: `templates.tab.publish`, `templates.publish*`,
  `templates.slot.*`, `templates.weekday.*`, `templates.nextUpload`,
  `startTimes.*`.

### Playlists and notifications views (step F7)

DEC Q189-Q197, ADD sections 6 and 7.

- Components (Q196) in `ink.stroh.stfuok.adapter.ui.components`, each an
  fx:root component with its own view model of plain values, for the
  templates window now and the add-videos and edit-video dialogs later:
  `PlaylistTargetEditor` / `PlaylistTargetModel` ("Nach Upload in Playlist
  einfügen:" and the channel's cached playlists in YouTube's order, the
  choice only while ticked) and `NotificationSettingsEditor` /
  `NotificationSettingsModel` (the four old events with
  "Desktop-Benachrichtigung" and "E-Mail-Benachrichtigung",
  "E-Mail-Empfänger:").
- Templates window: tabs "Playlists" and "Benachrichtigungen"; opening also
  reads the cached playlists (a failed read leaves the choice empty) and
  whether the global mail login exists (Q97). "Speichern" sends
  `addToPlaylist`, `playlistId` and the notification settings with `update`.
- Playlist rules: a stored playlist missing from the cache shows as
  "Unbekannte Playlist (<id>)" and is kept until another is picked (Q191,
  deliberate difference: the old app silently switched to the first one); no
  stored playlist selects nothing (the old app showed the first one); an
  empty cache shows "Keine Playlists geladen", and ticked without a playlist
  adds to none (Q192).
- Mail parts are disabled without the mail login, with the hint to sign in
  under "Verwalten" > "Mailversand" (Q194, new text); stored mail flags stay.
  The receiver is not checked (Q195).
- Dialog "Playlists verwalten" (old W11, Q193) from "Verwalten" >
  "Playlists..." (only with a connected channel): Titel, Id, Erstelldatum
  (dd.MM.yyyy HH:mm in the system zone), "Playlists aktualisieren!"; a
  refusal shows its German text and keeps the list. The old sentence about
  the LPF thread is left out (Q19). Both dialogs are modal, so the templates
  window reads the cache when it opens.
- German texts for review: `playlistTarget.*`, `notificationSettings.*`,
  `playlists.*`, `templates.tab.playlists`, `templates.tab.notifications`,
  `menu.manage.playlists`.

### Archive tab (step F8)

DEC Q198-Q204, ADD section 3, test list docs/test-lists/F8.md.

- Archive entries keep the uploaded video's title (Q199): `ArchiveEntry.title`
  and `ArchiveEntryView.title` (null for hand-added files and blank titles),
  column `archive_entry.title` (migration V12 for SQLite and PostgreSQL),
  `"title"` in the export.
- Tab "Videos, die nicht hochgeladen werden sollen" in the main window
  (`ink.stroh.stfuok.adapter.ui.archive`: `ArchiveListModel`, `ArchiveRows`,
  `ArchiveController`, `archive.fxml`): only the connected channel's entries,
  else "nicht angemeldet" and disabled buttons (Q200). Columns Video (the
  title, else the file name; deliberate difference: the old app showed the
  full path), Pfad, Archiviert am (dd.MM.yyyy HH:mm in the system zone, new,
  Q202). Archive, sign-in and sign-out events read the shown page again.
- Pages of 50 with "Zurück", "Seite x von y" and "Weiter" (Q201, new); a page
  that no longer exists falls back to the last one.
- "Video hinzufügen" (file chooser "Videos zum ignorieren hinzufügen", all
  files, several at once) adds for the channel; already archived paths are
  skipped (Q24b). "In Warteschlange verschieben" and "Aus Archiv löschen" act
  on the selected rows (enabled only with a selection), without confirmation
  as in the old app; failed entries are skipped and listed in one warning
  dialog afterwards (Q203, new text).
- The ignore rules (underscore prefix, per-directory "ignore path") have no
  view of their own; the flag is in the paths dialog (Q198).

### Run controls (step F9)

DEC Q205-Q214, U1-U6, ADD section 8, test list docs/test-lists/F9.md.

- Core: the AutoUploader and the queue start and stop on their own. New
  `RunState.WATCHING` (the AutoUploader watches, the queue is stopped, found
  videos are queued, nothing uploads, the run never ends by itself).
  `StartAutoUploader.startQueue` (default true, the old behavior; false only
  watches, or joins a running queue), `startQueue` in WATCHING joins the
  watching AutoUploader. New `stopAutoUploader` (AUTO_UPLOADER -> QUEUE_ONLY,
  WATCHING -> STOPPED) and `stopQueue` (AUTO_UPLOADER -> WATCHING, QUEUE_ONLY
  and FINISHING -> STOPPED). New `changeEndAction` (end action and programs
  while the queue uploads, checked like at the start, end checked again;
  otherwise COMMAND_NOT_ALLOWED), so "Herunterfahren" can be chosen after the
  start as in the old app. The paths dialog counts WATCHING as running.
- View `run-control.fxml` above the queue list (`ink.stroh.stfuok.adapter.ui.run`:
  `RunControlModel`, `RunControlController`): group "Automatischer
  Videoupload" (state text, "AutoUploader starten", "Erweitert..." opening
  the start-times dialog of F6, "AutoUploader stoppen"), group
  "Warteschlange" (state text, "Warteschlange starten", split button
  "Warteschlange stoppen" with "Nach dem aktuellen Upload beenden"), and
  "Alles starten" / "Alles stoppen" for both (owner: deliberate difference to
  the old merged buttons). Starts need a connected channel; refusals show
  their German text in a warning dialog.
- "Am Ende:" with "Nichts tun", "Programm schließen", "Herunterfahren"
  (command and script follow in F9b, Q207); "Programmenden abwarten" only
  with an end action, ticking it or "..." opens the dialog "Prozesse wählen"
  (`ProcessesModel`, `ProcessesDialogs`, `processes.fxml`: tick, Name,
  Beschreibung, "Aktualisieren", "Bestätigen", "Abbrechen"); cancelling or
  choosing none unticks it; "Nichts tun" clears the programs. Each start
  takes the end action and programs; changes while the queue uploads are
  sent at once.
- A waiting shutdown shows "Der Computer wird um HH:mm:ss heruntergefahren."
  with "Herunterfahren abbrechen" (Q209).

### End actions "Befehl ausführen" and "Skript ausführen" in the UI (step F9b)

DEC Q207, Q114-Q121, I1-I8, V1-V4, test list docs/test-lists/F9b.md.

- `SettingsView` / `EditSettings` carry `endActions: EndActionSettings`; the
  settings dialog saves them with the rest (one "Speichern"). Saving checks
  nothing; an empty command line or a missing script refuses only the start
  of a run with that end action (END_COMMAND_MISSING, END_SCRIPT_MISSING).
- Settings dialog group "Aktion am Ende": "Befehlszeile:", "Programm
  schließen, wenn der Befehl startet", "Skript:" with "..." (file chooser
  "Skript wählen", all files, starting in the current script's folder;
  `ScriptFiles` seam), "Programm schließen, wenn das Skript startet".
- "Am Ende:" in the run controls lists all five end actions; "Programmenden
  abwarten" works with every one but "Nichts tun".

### Video details editor (step F10a)

DEC Q215, Q221-Q223, test list docs/test-lists/F10a.md; old C3 EditVideoGrid.

- `ink.stroh.stfuok.adapter.ui.components.VideoDetailsModel` and the fx:root
  component `VideoDetailsEditor` (video-details-editor.fxml) for the
  add-videos dialog (F10b) and "Details bearbeiten" (F10c): tabs
  "Allgemeine Daten", "Benachrichtigungen" and "Playlists" (the F7
  components). The model works on `VideoDetails` and `NotificationSettings`;
  `fill(...)` takes the category, language and playlist choices, the mail
  login and whether it is a new upload; `details()` and
  `notificationSettings()` give the edited values back.
- Tags joined and split at "," (trimmed, empty ones dropped, Q39b); nothing
  chosen keeps the stored category, language, license or privacy; an unset
  "Einbetten" or statistics switch stays unset until ticked.
- Old counters "Zeichen vergeben: n von 100. Übrig: m Zeichen" (title 100,
  description 5000, tags 500 joined with ",", tags over 100 named).
- "Video geplant veröffentlichen" only with "Privat" (other privacy unticks
  it); the date in the system zone. Notify subscribers, auto levels and
  stabilize only for a new upload. "Speziell für Kinder" added (B3).
- Thumbnail "[...]" with an image filter (jpg, jpeg, png, gif, bmp) and
  "Alle Dateien" (`ImageFiles` seam).

### Add-videos dialog (step F10b)

DEC Q1, Q56-Q59, Q215-Q223, W1, test list docs/test-lists/F10b.md; old W3 and W4.

- Queue "+" in the "Warteschlange" group (tooltip "Videos hinzufügen", only
  with a channel) opens "Videos in die Warteschlange einreihen"
  (`ink.stroh.stfuok.adapter.ui.addvideos`: `AddVideosModel`,
  `AddVideosController`, `AddVideosDialogs`, add-videos.fxml).
- The drafts stay in the dialog until "Hinzufügen" (ManualUploadPort): "+"
  ("Bitte die Videos zum Hinzufügen auswählen.") prepares the files on the
  core executor while "Videos werden vorbereitet ..." shows and the buttons
  are disabled; missing files come in one message; duplicates get "(bereits
  in der Warteschlange)" or "(bereits hochgeladen)" and are not blocked.
- Several rows can be selected; the details editor (F10a) shows the focused
  row and keeps its edits per draft. "↑", "↓", "-" (discard), "x" (discard
  all), "T" opens "Template zum Einspielen auswählen" (select-template.fxml,
  the channel's templates without binned ones); "Einspielen" replaces the
  selected drafts and their edits.
- "Hinzufügen" queues every draft in list order with its edits and closes;
  a refusal shows its German text and keeps the dialog. "Abbrechen" or
  closing discards the drafts without asking.

### "Details bearbeiten" and clearing the queue (step F10c)

DEC Q216, Q217, W2, test list docs/test-lists/F10c.md; old W5 and W1 "x".

- Core `QueuePort.clear(ClearQueue(accountId))` (CONTROL_QUEUE): removes every
  entry of the account, all before the first QUEUE_ENTRY_REMOVED so the
  upload routine starts none of them; a running upload is cancelled by the
  routine. `QueueEntryView.videoUploaded` tells whether the video is on
  YouTube already.
- Queue "x" in the "Warteschlange" group (tooltip "Warteschlange leeren",
  only with a channel) asks the old question "Warteschlange wirklich
  leeren?" with "Ja" / "Nein".
- Upload item menu "Details bearbeiten" in every state but "Erfolgreich
  hochgeladen" opens "Hochzuladendes Video bearbeiten"
  (`ink.stroh.stfuok.adapter.ui.editvideo`: `EditVideoModel`,
  `EditVideoController`, `EditVideoDialogs`, edit-video.fxml) with the
  details editor of F10a. The insert-only options show while the video is
  not uploaded yet (deliberate refinement of the old "never in W5").
  "Übernehmen" sends the details and notifications with the version read at
  opening; a refusal (for example a version conflict) shows its German text
  and keeps the dialog.

### Updater views (step F11)

ADD 10, DEC Q61-Q66, Q224, W3, test list docs/test-lists/F11.md; old W12 and W13.

- The release notes are Markdown (DEC Q397, step AC7, replaces the WebView of
  Q224; javafx-web is gone): `MarkdownNotes` (new dependency commonmark-java,
  only in stfu-ok-adapter-ui) turns them into styled lines, `NotesArea` (a
  read-only RichTextFX area in `NotesView`) shows them; a link opens in the
  system browser by a click or by Enter with the caret inside it; "Im Browser
  öffnen" in both windows opens the notes' page on GitHub, where a screen
  reader can read them.
- Start (desktop): once the main window shows, the release notes show when
  the core has notes for this start, then the update check runs; no offer or
  a failed check shows nothing (Q66).
- "Update verfügbar" (`UpdateModel`, `UpdateController`, `UpdateDialogs`,
  update.fxml): "Version {0} ist verfügbar.", the notes, "Installieren" and
  "Später"; a link-only offer (Linux, unpackaged builds) shows "Zur
  Download-Seite". While uploads run "Installieren" asks "Jetzt
  installieren", "Nach den Uploads installieren" or "Abbrechen" (Q62, new
  question text). The download shows "Update wird heruntergeladen ..." with
  a moving bar (the core gives no percentage); UPDATE_PENDING shows "Das
  Update wird nach den Uploads installiert." with "Installation abbrechen";
  UPDATE_FAILED shows the German text of its code with "Erneut versuchen";
  UPDATE_HANDED_OVER closes the app like "Beenden".
- "Neue Funktionen von STFU-OK" (`ReleaseNotesModel`, `ReleaseNotesController`,
  `ReleaseNotesDialogs`, release-notes.fxml): "Neue Funktionen dieser
  Version:", the notes, "Beim nächsten Start anzeigen" (option
  showReleaseNotes), "Schließen"; also from the new menu "Hilfe / Support" >
  "Neue Funktionen" ("Keine Versionshinweise vorhanden." without notes).
- Settings dialog group "Updates": "Neue Funktionen beim Start anzeigen",
  "Vorabversionen anbieten", saved with "Speichern".

### Closing, help menu, one instance, background (step F12)

DEC Q225-Q232, X2, Z1, Z2, test list docs/test-lists/F12.md; ADD section 11.

- Closing the main window hides it; uploads, the AutoUploader and
  notifications go on. The first time an information dialog says so ("Der
  Uploader läuft im Hintergrund weiter. Zum Beenden: Datei > Beenden.");
  the marker file "background-hint-shown" beside the database remembers it.
- "Datei" > "Beenden" ends the app; while the queue uploads it asks the old
  question "Schließen bestätigen" (`QuitModel`). The end action "Programm
  schließen" and the update hand-over end without asking.
- One instance per data folder (the folder of the database file):
  `InstanceLock` ("instance.lock", freed by the OS when the process ends)
  and `InstanceChannel` (Unix domain socket "instance.sock", also on Windows
  10+). A second start sends "show" before Spring starts and ends with exit
  code 0; the running app brings its window back (`ShowRequests`,
  `MainWindow.bringBack`). On macOS clicking the Dock icon does the same.
- "Hilfe / Support" > "Logverzeichnis öffnen" opens the logs folder
  (`SystemFolders`).
- Manual checklist per OS (Windows, macOS, Linux): close the window during
  an upload (it goes on, the hint shows once); start the app again (the
  window comes back, no second window); "Beenden" during an upload asks;
  kill the app and start again (the lock is free); macOS: click the Dock
  icon while hidden.

### Template recycle bin (step F14)

Owner request, DEC Q168, Q175-Q180, Q237, Q238, Z3, Z4, test list docs/test-lists/F14.md.

- Core `TemplateBinPort` (`TemplateBinService`): `binned` (newest removal
  first), `restore` (back in use at its kept place, TEMPLATE_ADDED),
  `deleteForever` (its paths switch to the empty default template, queue and
  archive entries lose the reference, then the template is deleted;
  TEMPLATE_DELETED) and `emptyBin`. Only templates in the bin; changes need
  CHANGE_CONFIGURATION. `TemplateRepository.delete` and
  `ArchiveRepository.forgetTemplate` on both databases.
- Dialog "Template-Papierkorb" from "Verwalten" > "Template-Papierkorb..."
  (only with a channel, `ink.stroh.stfuok.adapter.ui.templatebin`): Name,
  Entfernt am, "Wiederherstellen", "Endgültig löschen" and "Papierkorb
  leeren" (both ask first), "Schließen".

### Script autocompletion (step F15)

Owner request, ADD section 1, DEC X1, Q233-Q236, test list docs/test-lists/F15.md.

- `ink.stroh.stfuok.adapter.ui.completion`: `ScriptCompletion` (no JavaFX)
  finds the word before the caret (nothing after ".", in a string or a
  comment) and proposes the built-ins (ReadFile, FindNumber,
  RemoveLeadingZeros, both spellings, with parameters), the constants (file,
  filename, fileext, filenameext, folder, foldername, template) and the
  template's field names first, then Kotlin keywords and names used in the
  same text; alphabetical ignoring case. A function is inserted with "()"
  and the caret between them.
- `CompletionPopup` next to the editor: Ctrl+Space opens it, two typed
  letters open it by themselves, Enter or Tab insert, Esc closes, Up and
  Down move, a double click inserts. No new dependency.
- In the templates window: the preparation and cleanup scripts everywhere,
  title, description and tags only inside a <<< ... >>> block.

### English and the language selection (step F13)

DEC X3, Q239-Q245, Z5-Z7, test list docs/test-lists/F13.md.

- Every bundle has an English file next to the German base file
  (`messages_en`, `desktop_en`, `mail_en`, `youtube_en`, `persistence_en`);
  the i18n checks require the same keys and placeholders in both.
- The language is stored as the setting `ui.language` (both databases, the
  export). Without it the app starts in German on a German system, else in
  English (`UiLanguage.atStart`). The UI, desktop notifications, mails, the
  sign-in page, YouTube's category and language names and the release notes
  (`release-notes-en.md`, else the German ones) follow it; logs stay English.
- Settings dialog, group "Sprache": "Deutsch" / "English". Since F16 a new
  language applies at once (see below).

Glossary of fixed terms (the same in both languages): STFU, AutoUploader,
Template, Updater; German "Warteschlange" is "Queue", "Papierkorb" is
"recycle bin", "Aktion am Ende" is "Action at the end", "Ordnerüberwachung" is
"Folder watching".

### Live language change (step F16)

Owner request, DEC X5, Q246-Q250, Z8, test list docs/test-lists/F16.md.

- `UiMessages.switchTo` changes the texts of the running app and tells its
  listeners; "Speichern" in the settings stores the language, then switches.
- The main window builds its view again in place (new texts and title, the
  same tab); the old view's models stop following the events; the start
  steps (release notes, update check) run with the first view only.
- Desktop notifications, mails, the sign-in page, the release notes and
  YouTube's category and language names read the current language each time.
- The release notes window closes on a switch; the update offer opens again
  in the new language (Z8).

### Upload and queue fixes (step F17)

Owner review, DEC X6, Q251-Q255, Z9, test list docs/test-lists/F17.md.

- The YouTube adapter streams each chunk from the file while sending and
  shows the bytes sent at least twice a second; the resume point stays per
  confirmed chunk.
- Resume data is saved without a new version of the entry
  (`QueueRepository.saveResumeData`), so edits during an upload work.
- A successful upload stays in the queue and is archived at once; "Details
  bearbeiten" stays offered; an edit lets it wait for only the changed steps.
- Categories and languages of every signed-in channel load again at start.

### UI revamp (step F18)

Owner review, DEC X6, Q256-Q259, Z10, test list docs/test-lists/F18.md,
docs/analysis/11-layout-old.md.

- `ui/stfu-ok.css` is the one stylesheet; `FxmlViews` adds it and the class
  `stfu-view` to every view: 10 px to every window edge (the main window's
  menu bar spans the width), 10 px gaps in every form grid, tab content
  inside a border with 10 px inside.
- Run controls: start and stop are shown one at a time; a running
  AutoUploader shows only "Stoppen"; button texts are never cut.
- Templates window: the list buttons share one width (class `tool-column`,
  also in the paths dialog); expert mode shows the script values in a table
  and the built-in functions as read-only, highlighted Kotlin with comments.
- Settings dialog: single controls of a group start at the left.

## Playlist service core (`stfu-ok-playlistservice-core`, step PS2)

The core of "STFU-OK Playlistservice", the separate headless service that
adds videos to playlists once they are public (phase PS, DEC "Answers in
PS1"). It shares no code with `stfu-ok-core` (PS2 P1); the architecture tests
check it as a core of its own (`stfu-ok-app` has it on its test classpath for
that only).

- Inbound ports: `ChannelPort` (link with code, PKCE verifier and redirect
  URI, list, unlink with tasks and credential, playlists of a channel),
  `TaskPort` (create, edit, retry, delete, delete all of a channel, list
  with filters), `ServiceStartPort`. No per-method permissions: the access
  key grants everything (PS2 P2). Edits carry the task's version; an older
  one is `VERSION_CONFLICT` (P5).
- Outbound ports: `ChannelRepository`, `TaskRepository`, `TokenStore`
  (opaque credential per channel), `YouTubePort` (link, playlists, video,
  playlist, contains, add; failures are TEMPORARY, QUOTA, PERMANENT or
  REVOKED), `SchedulerPort`; plus `java.time.Clock` and a
  `RandomGenerator`.
- `TaskEngine` keeps one timer for the next due task and runs due tasks one
  after another in time order. It expects one call at a time (P7): PS5 runs
  the API and the timer on one thread.
- A run: count the attempt, load video and playlist (titles refreshed),
  missing video or playlist fails. Only "public" counts: a future publishAt
  makes the task due 10 s after it, any other non-public video is checked
  every hour and fails after 30 days in a row (Q282, P9). A video already in
  the playlist finishes without adding (Q284).
- Failures (Q283): temporary ones are retried after 1, 5, 15, 60 minutes,
  then hourly, and fail after 7 days in a row (any answer ends the series);
  QUOTA makes the task wait for midnight America/Los_Angeles plus 1-59
  random minutes, and no task runs until then (P3; read from the stored
  task, so a restart keeps it); PERMANENT fails at once; REVOKED marks the
  channel "needs sign-in", its tasks wait uncounted until it is linked again.
- A failed or waiting task keeps `lastError` with a stable `TaskErrorCode`
  for the window and a detail for the log; `SecretText` removes Google token
  shapes from every detail (test 31). `changedAt` and the filter
  `changedAfter` let clients notice new failures (P4).
- Old behavior kept and the deliberate differences:
  [docs/analysis/15-playlistservice-old.md](docs/analysis/15-playlistservice-old.md)
  sections 6 and 10; characterization tests in
  `LegacyPlaylistServiceCharacterizationTest`.

## Playlist service persistence and tokens (step PS3)

The service keeps its own data, apart from stfu-ok's (DEC Q290). Neither
module uses `stfu-ok-core` or a stfu-ok adapter (architecture rule, PS3 P1);
what both programs share lives in `stfu-ok-jdbc-support` and `stfu-ok-os-secrets`.

- Instance folder: `stfu-ok-playlistservice` in the application data
  directory of the account that runs the service (`%APPDATA%`,
  `$XDG_DATA_HOME` or `~/.local/share`, `~/Library/Application Support`),
  or the folder given with `stfuok.playlistservice.folder`. A system service
  runs as the user who set it up and finds the same folder (DEC Q311); a
  custom `$XDG_DATA_HOME` is not seen by a system service, so the setup
  (PS9) writes the folder into the service definition.
- Database: SQLite file `playlistservice.db` in the folder by default, or
  PostgreSQL. `playlistservice.properties` in the folder (optional; the
  service's one settings file since PS5, formerly `database.properties`) and the same
  keys on the command line or in the environment (which win) choose it:
  `stfuok.playlistservice.database.vendor` = `sqlite` | `postgresql`,
  `.postgresql.host` (`localhost`), `.port` (`5432`), `.name` and `.user`
  (both `stfu_ok_playlistservice`), `.password-file`. The password comes
  from `STFUOK_PLAYLISTSERVICE_DATABASE_PASSWORD` or the password file, never
  from `playlistservice.properties`. A failed PostgreSQL connection ends the start
  with one English message (host, port, database, user, kind of problem,
  never the password); there is no fallback to SQLite.
- Schema: tables `channel` and `task`, Flyway migrations in
  `db/playlistservice/{sqlite,postgresql}`; instants as epoch milliseconds,
  enums as text, an unknown stored value is rejected when read. Ids are
  never used again. Before a non-empty SQLite file is migrated, a copy goes
  to `backups/playlistservice-<UTC time>-v<version>.db` (newest 10 kept);
  for PostgreSQL use `pg_dump`.
- Tokens (DEC Q291): at start the service probes the secure storage of the
  running account (no write). If it opens, tokens go there (service
  `stfu-ok-playlistservice`, entry `channel/<id>`); else into
  `tokens.properties` in the folder. The choice is logged once at INFO;
  on a server without a desktop session the file is the normal case.
  **The token file is not encrypted.** Only file permissions protect it:
  it is readable and writable by its owner only (POSIX 600; on Windows an
  ACL with only the running user), a file others could read is narrowed at
  start with a warning, and it is written atomically. Whoever can read the
  service account's files can use its YouTube sign-ins; keep backups of the
  folder as private as the folder. A file that cannot be read is renamed to
  `tokens.properties.unreadable-<UTC time>` and its channels need a new
  sign-in. With the secure storage active, a token found only in the file
  moves into it; a token that only an unreachable secure storage holds (a
  user service switched to a system service) is not found, so that channel
  needs a new sign-in (moving tokens during the setup: PS9).
- Data of the old service (Derby, `./data`) is not imported (DEC Q296): its
  tokens belong to the old OAuth client; channels are linked again.
- Wiring: `ServicePersistenceConfiguration` and
  `ServiceCredentialsConfiguration` carry no `@Configuration` on purpose, so
  stfu-ok's component scan never starts them; the service app (PS5)
  imports them.

## Playlist service YouTube adapter (`stfu-ok-playlistservice-youtube`, step PS4)

The service never signs in itself and never sees a password: the user signs
in on the desktop (the window, PS7a), and the window sends only the
authorization code, the PKCE verifier and the redirect URI. The service
redeems them with its own copy of the app's OAuth client and keeps the
refresh token (DEC Q279). Neither this module nor its tests use `stfu-ok-core`
or `stfu-ok-adapter-youtube`.

- Client data: the same desktop OAuth client as stfu-ok (a code can only be
  redeemed by the client it was issued for). From `STFUOK_GOOGLE_CLIENT_ID`
  and `STFUOK_GOOGLE_CLIENT_SECRET` (blank counts as not set), else from the
  client JSON named by `stfuok.playlistservice.google.client-file` (command
  line or environment). Without a client the start is refused with one
  English message naming both. Releases build the client in (phase G).
- Permission: only the scope `https://www.googleapis.com/auth/youtube`
  (DEC Q280); a sign-in that did not grant it is refused, as is one without
  a refresh token or a Google account without a channel.
- Tokens: the token store keeps only the refresh token per channel. Access
  tokens live in memory and are refreshed a minute before they expire; a
  refresh token Google replaces is saved; a channel linked again drops its
  old access token. A 401 from YouTube gets one refresh and one repeat.
- Calls and quota cost: video status (`videos.list`, 1 unit), playlist by id
  and the channel's playlists (`playlists.list`, 1 unit per page of 50),
  "already in the playlist?" (`playlistItems.list` with `videoId`, 1 unit,
  DEC Q284), add (`playlistItems.insert` without a position, so the video
  is appended, 50 units). A privacy value other than public or unlisted
  counts as private. Every call has a 20 s connect and 60 s read timeout and
  follows the JVM's proxy settings; the adapter itself never retries.
- Failures (DEC Q283; the core decides what happens next):
  temporary = network failure or timeout, HTTP 5xx, 429, 409 and 403
  `rateLimitExceeded` / `userRateLimitExceeded`; quota = 403
  `quotaExceeded` / `dailyLimitExceeded`; revoked = 401, a refused refresh
  token, or no token stored for the channel ("Anmeldung erforderlich");
  permanent = everything else (400, 403 forbidden, video or playlist not
  found, playlist full). A failure text is "<status> <reason>: <YouTube's
  message>" or the exception's class and message; it never holds a token,
  code, verifier or the client secret, and the adapter logs nothing.
- Not done here: revoking the token at Google when a channel is unlinked
  (not part of the port); no test against the real API.
- Wiring: `ServiceYouTubeConfiguration` carries no `@Configuration` on
  purpose (like PS3); the service app (PS5) imports it.

## STFU-OK Playlistservice app and API (`stfu-ok-playlistservice-app`, step PS5)

The service is its own headless program (DEC Q302): no window, no tray, the
same on every machine. The client is described below (PS6); the window in
stfu-ok (PS7a), the control program (PS7c) and the service setup (PS9) come
later.

- Running: `java -jar stfu-ok-playlistservice-app/target/release/stfu-ok-playlistservice.jar`
  (the release name, PS10; the same as `...-<version>-exec.jar`). It runs in the foreground until stopped;
  Ctrl+C or SIGTERM stop it gracefully (no new requests, a running task run
  finishes, at most 30 s). A refused start ends with exit code 1 and one
  English line: another service on the same instance folder (lock file
  `playlistservice.lock`), a port in use, an invalid setting, an unusable
  certificate or access key file. It needs the Google client data of PS4.
- Instance folder (PS3): `playlistservice.properties` (settings, optional),
  `access-key`, `tls/` (the self-signed certificate), `logs/playlistservice.log`
  (English, 10 MB per file, 100 MB in all), `playlistservice.db`,
  `tokens.properties`, `backups/`, `playlistservice.lock`.
- Settings (DEC Q309): every key in `playlistservice.properties`; a start
  argument (`--key=value`) or an environment variable (Spring's relaxed name,
  e.g. `STFUOK_PLAYLISTSERVICE_SERVER_PORT`) wins over the file.
  | Key (prefix `stfuok.playlistservice.`) | Default | Meaning |
  |---|---|---|
  | `server.port` | 45892 | the HTTPS port |
  | `server.reachable-from-other-computers` | false | false: only this computer (127.0.0.1); true: all interfaces (DEC Q308), protected by TLS and the access key; the OS firewall may ask |
  | `tls.certificate`, `tls.private-key` | none | a PEM certificate (chain) and its unencrypted key |
  | `tls.keystore`, `tls.keystore-password-file` | none | or a PKCS12 keystore; its password from `STFUOK_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD` or the file |
  | `log-level` | info | trace, debug, info, warn, error |
  | `setup-question` | ask | ask or never (the first-start question of PS9) |
  | `database.*` | sqlite | see PS3 |
  An invalid value refuses the start naming key and value, never a password.
  Log level and setup question can also change through the API while the
  service runs: they apply at once and are written into the file; an answer
  says when a start argument or environment variable overrides the key at
  the next start. Port, address, certificate and database need a restart.
- HTTPS only (DEC Q277, Q307): a given certificate (for example Let's
  Encrypt, or behind a reverse proxy such as nginx or Caddy) is used as it
  is. Without one, the first start creates a self-signed certificate (EC
  P-256, 10 years, `CN=STFU-OK Playlistservice`, names localhost, 127.0.0.1,
  ::1 and the host name) in `tls/`, the key owner-only. Its SHA-256
  fingerprint is logged at every start, so the user can compare it when the
  client trusts it on first use (PS6). Plain HTTP gets no API answer (Tomcat
  only answers its fixed 400 "requires TLS").
- Access key (DEC Q278): 32 random bytes (Base64url) in the owner-only file
  `access-key`, created at the first start; the log names the file, never
  the key. Every call except `GET /api/v1/version` needs
  `Authorization: Bearer <key>`. `POST /api/v1/access-key` creates a new key,
  answers it once, and the old one stops working at once. An access-key file
  that cannot be read refuses the start (no silent new key).
- API `/api/v1` (DEC Q275), JSON, times as ISO-8601 UTC, states and codes by
  name: `GET /version`; `GET|POST /channels` (link with code, codeVerifier,
  redirectUri), `DELETE /channels/{id}`, `GET /channels/{id}/playlists`,
  `DELETE /channels/{id}/tasks`; `GET /tasks` (query: channel, state, text,
  from, to, id, changedAfter; state and id may repeat), `POST /tasks`,
  `PUT /tasks/{id}`, `POST /tasks/{id}/retry`, `DELETE /tasks/{id}?version=`;
  `GET|PUT /settings`; `POST /access-key`; `GET /sign-in` (PS7a: the OAuth
  client id the service redeems codes with and the scope, for the window's
  sign-in); `POST /stop` (PS7c: answers 202, then the service ends like
  Ctrl+C; the control program's "Stoppen"). Errors are
  `{"code", "category", "detail"}`: INVALID_INPUT 400, NOT_FOUND 404,
  CONFLICT 409, AUTHORIZATION_REQUIRED 422 (the YouTube sign-in),
  QUOTA and TEMPORARY_FAILURE 503, ACCESS_DENIED 401, INVALID_REQUEST 400
  (bad JSON, field or parameter; a wrong method or media type keeps 405 or
  415), NOT_FOUND 404 (unknown path), INTERNAL 500 (details only in the log).
  The codes never change. The old service's API is not kept (deliberate).
- Inside: every use case and every timer run share one thread (PS2 P7), so
  an answer may wait while a task run calls YouTube. At start the tasks that
  became due while the service was off run once (DEC Q300). Spring Boot's
  Flyway auto-configuration is off; the service migrates its own database.
  stfu-ok's component scan leaves out `ink.stroh.stfuok.playlistservice`.
- Tests: MockMvc slices on the core with the testkit fakes; full-app ITs
  (`PlaylistServiceIT`) start the real service on a temporary folder with
  SQLite, FakeYouTube and real HTTPS.

## Playlist service client (`stfu-ok-playlistservice-client`, step PS6)

What the window (PS7a), stfu-ok (PS7b, PS8) and the control program (PS7c)
use to talk to the service. The caller gives address, access key and the
remembered fingerprint and stores what the user accepts; the client stores
nothing.

- Module: package `playlistservice.api` holds the JSON types of the API
  (`ChannelJson`, `TaskJson`, ...; the service uses the same classes) and
  `Api.BASE` `/api/v1`, `Api.VERSION` 1. Package `playlistservice.client`
  holds the port `PlaylistServiceClient` (one blocking, thread-safe call per
  API call; never on the JavaFX thread) and `HttpPlaylistServiceClient` on
  java.net.http and Jackson 3. Every call answers `ClientResult.Success` or
  `ClientResult.Failure`, never an exception.
- Address (X9): `host` or `host:port` (IPv6 in brackets) means HTTPS on that
  port, default 45892; `https://host[:port][/prefix]` is used as given
  (default 443, the prefix for a reverse proxy). Blank, `http://` or another
  scheme, user info, query, fragment or a port outside 1..65535 give
  `InvalidAddress` without a request.
- Trust (DEC Q277, Q307), in this order: (1) the Java runtime's trust store
  (the public CAs, Let's Encrypt among them) with the usual host-name check;
  (2) the remembered SHA-256 fingerprint of the certificate, in the format
  the service logs (`AB:CD:...`; any case, with or without `:` or spaces),
  without host-name check; (3) else `UnknownCertificate(fingerprint,
  subject)` when nothing is remembered (trust on first use: the caller shows
  the fingerprint and connects again with it once the user accepts), or
  `CertificateChanged(remembered, presented)` (refused, the caller warns).
  The access key is sent only after the handshake; redirects are never
  followed; there is no plain HTTP.
- Version (DEC Q295): before the first keyed call of a client the client asks
  `GET /version`; another `apiVersion` than 1 gives `IncompatibleVersion`
  ("Version des Playlistservice passt nicht") and no keyed call is made. A
  fitting answer is kept until a call is unreachable. `testConnection()`
  ("Verbindung testen") always checks the version, then the key, and answers
  version, API version and how the certificate was trusted.
- Errors: `InvalidAddress`, `Unreachable(reason)` (refused, unknown host,
  timeout, broken TLS), `UnknownCertificate`, `CertificateChanged`,
  `IncompatibleVersion`, `AccessDenied` (401), `ServiceError(status, code,
  category, detail)` with the service's codes unchanged, `UnexpectedAnswer`
  (another status, a redirect, a body that is not the expected JSON).
- Network: connect timeout 20 s, request timeout 60 s, the system's proxy
  selection like the Updater, User-Agent `stfu-ok-playlistservice-client`.
  DEBUG log lines hold method, path and status only, never the key, a
  sign-in code or a verifier.
- `renewAccessKey()` answers the new key once and the client uses it from
  then on; the caller stores it.
- Tests: the client's own tests run against loopback HTTPS stubs with test
  certificates (BouncyCastle in test scope). `FakePlaylistServiceClient`
  (testkit) runs the PS2 core with the in-memory fakes behind the port and
  can fail like a connection (`failNext`, `failAll`, `heal`). The contract
  `PlaylistServiceClientContract` runs on the fake and, as
  `HttpClientContractIT`, on the HTTP client against the real service;
  `ClientTrustIT` checks trust on first use, a changed certificate and a
  CA-issued certificate on the real service.

## Playlist service window (`stfu-ok-playlistservice-window`, step PS7a)

One fx:root component, `PlaylistServiceWindow`, that stfu-ok (PS7b) and the
control program (PS7c) both show (DEC Q272). It talks to the service only
through the PS6 client, so it works the same for a service on this
computer, in the LAN or on the internet.

- The host passes a `WindowContext`: the client, the address it shows, the
  locale, a worker executor (the window runs its calls one after another on
  it, `SerialExecutor`), the JavaFX executor, a waiter for the sign-in's
  redirect, the time zone, a browser function (answers whether it could
  open the address), a `Ticker` for the refresh, the callback that stores a
  renewed access key, and optionally "Einstellungen öffnen". It calls
  `open()` when shown, `close()` when hidden, `switchLanguage(locale)` on a
  language change (views built again in place; tab and filters kept).
- Texts from the own bundle `i18n/playlistservice-window` (German base,
  English); stfu-ok-app's i18n checks cover it, and each module's FXML keys are
  checked against that module's bundles.
- Status line: address, version, state ("Verbunden", "Nicht erreichbar",
  "Zertifikat unbekannt", "Zertifikat geändert", "Zugangsschlüssel falsch",
  "Version des Playlistservice passt nicht", ...), "Erneut verbinden".
- Tab "Kanäle": the linked channels; "Kanal verknüpfen ..." signs in on this
  computer (DEC Q279): `GET /sign-in` gives the service's client id, the
  shared loopback receiver (`stfu-ok-oauth-loopback`, 127.0.0.1, random port,
  "state" checked) waits for Google's redirect, PKCE S256; only code,
  verifier and redirect URI go to the service. A pasted address finishes it
  too (browser on another computer). "Verknüpfung lösen" asks first.
- Tab "Aufgaben": filters (channel, state, text in the titles, from/to as
  whole days in the system zone), the table (video, playlist, time, state,
  attempts, last error as text), "Neu ...", "Bearbeiten ...", "Löschen",
  "Erneut versuchen" (failed tasks), "Alle löschen" (the filter's channel).
  The task dialog loads the channel's playlists through the service or
  takes a typed link or id; a refusal keeps it open with its text, a
  version conflict reloads the list. While shown, the tasks are read again
  every 60 s.
- Tab "Einstellungen" (DEC Q309): log level and the setup question, with a
  hint when a start argument or environment variable overrides them;
  "Neuen Zugangsschlüssel erstellen" hands the new key to the host.
- Tests: view models against `FakePlaylistServiceClient` with queue
  executors (threading visible), the component and a smoke test on
  JavaFX's headless platform.

## Playlist service in stfu-ok (step PS7b)

stfu-ok keeps the connection to the playlist service and shows the PS7a
window (DEC Q272, Q289).

- Stored: `PlaylistServiceSettings` {enabled, address, trustedFingerprint}
  in `app_setting` (`playlistService.*`, installation-wide); the access key
  only in the credential store, global secret
  `playlist-service-access-key`, never in the database, the export or a
  log. Migration 13 removes the old placeholder rows (host, port, user);
  the export writes enabled, address and trustedFingerprint.
- Core: `PlaylistServiceConnectionPort` (`PlaylistServiceConnectionService`)
  with `connection` (READ), `saveConnection`, `testConnection`,
  `storeRenewedKey` and `clientSettings` (CHANGE_CONFIGURATION). Switched
  on, a blank or invalid address and a missing key are `INVALID_SETTING`
  (`playlistServiceAddress`, `playlistServiceAccessKey`); a refusing
  credential store is `CREDENTIAL_STORE_FAILED`. The outbound
  `PlaylistServiceConnector` checks addresses and tests a connection; its
  adapter `ClientPlaylistServiceConnector` (`stfu-ok-adapter-playlistservice`)
  uses the PS6 client, `FakePlaylistServiceConnector` (testkit) is the fake,
  `PlaylistServiceConnectorContract` runs on both.
- Settings dialog, group "Playlistservice": "Playlistservice verwenden",
  address (default `localhost`, the client adds port 45892), access key
  (empty = keep the stored one; the prompt says "gespeichert" or "nicht
  gespeichert"), "Zertifikat: ..." with "Vergessen", "Verbindung testen"
  with its answer. The test uses the values in the dialog: an unknown
  certificate asks "Diesem Zertifikat vertrauen?" (yes takes it and tests
  again), a changed one is refused with a warning (forget it, then test
  again, when the change is expected). Another address forgets the
  certificate. "Speichern" stores the general settings, then the
  connection; a refused connection keeps the dialog open.
- "Verwalten" > "Playlistservice..." (no channel needed) opens one window
  (`PlaylistServiceWindows`, `adapter.ui.playlistservice`): "Der
  Playlistservice ist nicht eingerichtet." with "Einstellungen öffnen"
  while it is off or has no address or key, else the PS7a window with an
  HTTPS client of the stored connection. Its client calls run on virtual
  threads, the refresh on stfu-ok's scheduler (`SchedulerTicker`), the
  browser through `java.awt.Desktop` (`WindowBrowser`). A renewed key is
  stored; if the credential store refuses it, a warning shows the key once
  in a read-only field to copy. A language change switches the open
  window; after "Speichern" in the settings it connects again.
- Not here: the upload step (PS8), the control program (PS7c), setting up
  the service as an OS service and its question in stfu-ok's window (PS9).

## Upload step through the playlist service (step PS8)

DEC Q281, Q288, Q254, Q321-Q323, test list docs/test-lists/PS8.md.

- One playlist per template (Q288 a) and its route: "direkt nach dem
  Upload" (the PLAYLIST step, as before) or "über den Playlistservice,
  sobald das Video öffentlich ist" (`Template.playlistViaService`). The old
  separate service playlist and service account are gone (migration 14).
  A queue entry takes the route from its template and its editor shows it
  too (Q321 a); the entry keeps the service's task id (migration 15).
- The step PLAYLIST_SERVICE runs instead of PLAYLIST on the service route,
  in the routine itself (`PlaylistServiceStep`, it answers at once). It
  finds the service's channel by the account's channel id (Q281 a),
  creates the task for the uploaded video, due at publishAt when the
  video is scheduled, else now, and keeps the task id.
- Failures: unreachable, quota or a refusal are a failed attempt and are
  retried like every step (after the last one UPLOAD_FAILED). No playlist
  service set up (`PLAYLIST_SERVICE_NOT_SET_UP`) or the channel not linked
  there (`PLAYLIST_SERVICE_CHANNEL_MISSING`) fail the entry at once, with
  their texts in the queue and in the mails.
- Changes (Q254, Q322, Q323): changing playlist, route or publication time
  re-runs the step. An open task follows (updated; deleted for the direct
  route or without a playlist); a done task gets a new one for another
  playlist, nothing for another time only.
- Core port `PlaylistTaskPort` (replaces the design-only
  `PlaylistScheduleService`): `channelOf`, `create`, `update`, `delete`,
  `state`; the adapter `ClientPlaylistTaskPort` uses the PS6 client with
  the stored connection (PS7b); `FakePlaylistTaskPort` and
  `PlaylistTaskPortContract` in stfu-ok-testkit.

## Service setup (`stfu-ok-playlistservice-setup`, steps PS9a and PS9b)

DEC Q293, Q304, Q306, Q310, Q311, Q324-Q329, test list docs/test-lists/PS9.md.

- The service runs in the foreground; the system's service manager keeps it
  running. Every definition starts the running Java with the running JAR,
  `--stfuok.playlistservice.folder=<folder>` and
  `--stfuok.playlistservice.managed`, and restarts it after a failure.
- User service (PS9a): Linux with systemd a user unit
  `~/.config/systemd/user/stfu-ok-playlistservice.service`
  (`systemctl --user daemon-reload`, `enable --now`; lingering with
  `loginctl enable-linger`, through pkexec when needed); macOS a LaunchAgent
  `~/Library/LaunchAgents/ink.stroh.stfu-ok-playlistservice.plist`
  (`launchctl bootstrap gui/<uid>`); Windows a Task Scheduler task
  "STFU-OK Playlistservice" at log-on (`schtasks /Create /XML`). Other init
  systems, FreeBSD and containers: the server guide (PS10).
- State: "nicht eingerichtet", "Benutzerdienst" or "Systemdienst", read from
  the definitions; a definition whose Java or JAR is gone is reported for
  "Einrichtung erneuern". A failing command gives its output and leaves no
  half-written definition. A set-up service starts and stops through its
  manager (also the control program's "Starten" and "Stoppen").
- The question (Q306): the service asks before it starts, only in a
  terminal, without the managed flag (or systemd's INVOCATION_ID, launchd's
  XPC_SERVICE_NAME), with setup-question=ask and without a definition:
  "[b]enutzerdienst / [s]ystemdienst / [n]ein / nicht [m]ehr fragen"
  (German on a German system, else English). "Nicht mehr fragen" writes
  setup-question=never into playlistservice.properties. The control program
  asks the same when it shows the service on this computer, stfu-ok's window
  when its address is this computer; their answers "Benutzerdienst" and
  "Systemdienst" stop the service started by hand first.
- System service (PS9b, Q310, Q311, Q327): it starts with the computer and
  runs as the user who set it up (so it keeps that user's folder and tokens).
  The system's own admin prompt is asked for every change; a refused prompt
  changes nothing and says so. Linux: `/etc/systemd/system/stfu-ok-playlistservice.service`
  with `User=`, written through pkexec (desktop) or sudo (terminal), then
  `systemctl daemon-reload` and `enable --now`. macOS: the LaunchDaemon
  `/Library/LaunchDaemons/ink.stroh.stfu-ok-playlistservice.plist` with
  `UserName`, through osascript "with administrator privileges". Windows: the
  task "STFU-OK Playlistservice (System)" with a boot trigger, logon type S4U
  as the user and restart on failure, created through an elevated PowerShell
  (UAC). Without a login the OS secret store is often unreachable; the service
  then keeps the tokens in its owner-only token file and says so at INFO
  (PS3, Q311 a).
- The control program's menu "Dienst" (PS9b) offers by the state: "Als
  Benutzerdienst einrichten" and "Als Systemdienst einrichten" (not set up);
  "Zum Systemdienst wechseln" or "Zum Benutzerdienst wechseln", "Entfernen"
  (asks first, stops the service) and, for a definition whose Java or JAR is
  gone, "Einrichtung erneuern". Switching to the system service removes the
  user definition only after the system service runs; switching back removes
  the system service first (only one service can use the folder), then sets up
  the user service.
- Manual checklist (not testable automatically):
  - [ ] Linux: a start in a terminal asks; "b" leaves a running user service
        (`systemctl --user status stfu-ok-playlistservice`); a new terminal
        start does not ask; the control program starts and stops it.
  - [ ] macOS: the same with `launchctl print gui/<uid>/ink.stroh.stfu-ok-playlistservice`.
  - [ ] Windows: the same with the task in the Task Scheduler.
  - [ ] Linux: "s" (desktop: the pkexec dialog; terminal: sudo) leaves a
        running system service (`systemctl status stfu-ok-playlistservice`)
        that runs after a reboot without a login; cancelling the prompt
        changes nothing; "Dienst" switches to the user service and back and
        removes it.
  - [ ] macOS: the same with the password dialog and
        `sudo launchctl print system/ink.stroh.stfu-ok-playlistservice`.
  - [ ] Windows: the same with the UAC prompt and the task "STFU-OK
        Playlistservice (System)", which runs after a reboot before a log-on.

## Delivery and server guide (step PS10)

DEC Q293-Q295, Q304, Q305, Q311, Q330-Q332, test list docs/test-lists/PS10.md.

- The build writes both runnable JARs under their release names (Q298):
  `stfu-ok-playlistservice-app/target/release/stfu-ok-playlistservice.jar`
  and `stfu-ok-playlistservice-control/target/release/stfu-ok-playlistservice-control.jar`
  (copies of the `-exec` JARs; `ReleaseJarIT` starts the service JAR, which
  refuses to run without Google client data, and checks the control
  program's main class). Every build replaces both copies (BUG2: the copy
  skipped them before, as every JAR carries the fixed date 1980-02-01 of a
  reproducible build); both `ReleaseJarIT`s check that a copy has the bytes
  of its `-exec` JAR. The control program finds the service JAR next to
  its own JAR. Releasing them with stfu-ok, the start entry in the desktop
  packages and the Automatic Update follow in G1-G3, G6 and E13b.
- [docs/server-guide.md](docs/server-guide.md) (English): Java 25, running by
  hand, a dedicated account `stfu-ok-playlistservice`, every service manager
  with its ready file, certificates and reverse proxies, opening the port, the
  container, updates.
- Ready files in `packaging/playlistservice/`: systemd (system and user),
  OpenRC, runit, s6, dinit, SysV init, FreeBSD rc.d, launchd (agent and
  daemon), the Windows task (UTF-16, as Task Scheduler exports it), a
  Dockerfile on `eclipse-temurin:25-jre` (non-root, volume `/data`, port
  45892) with a compose file, nginx and Caddy examples. `ReadyFilesTest`
  (setup module) checks that the systemd, launchd and Windows files are the
  setup's own definitions and that every other file starts the same command,
  the account and the restart per file, the container and proxy settings, and
  that the guide links exactly these files.
- Manual checklist (not testable automatically):
  - [ ] `docker build` and `docker compose up -d` next to the release JAR; the
        access key is in the volume; stfu-ok connects.
  - [ ] Each init file on its system (at least systemd, OpenRC and FreeBSD):
        the service starts at boot as `stfu-ok-playlistservice` and again
        after `kill -9`.
  - [ ] nginx and Caddy in front of a service on the same machine.

## STFU-OK Playlistservice, the control program (`stfu-ok-playlistservice-control`, step PS7c)

The small desktop program of DEC Q302: the PS7a window without stfu-ok,
control of the service on this computer, tray icon and notices of failed
tasks (Q303). Answers Q312-Q320, test list docs/test-lists/PS7c.md.

- Running (until packaging in G):
  `java -jar stfu-ok-playlistservice-control/target/release/stfu-ok-playlistservice-control.jar` (PS10).
  One instance per folder (`stfu-ok-desktop-instance`, moved out of stfu-ok-app):
  a second start shows the running one and ends with exit code 0.
  `--stfuok.control.hidden` (the login start) keeps the window closed.
- Own folder `stfu-ok-playlistservice-control` in the application data, or
  `--stfuok.control.folder=`: `control.properties` (service folder, service
  JAR, "anderer Dienst" with address and certificate, language, "Kein
  Tray-Symbol sichtbar", notices off), `notices.properties` (last check),
  `background-hint-shown`, the instance lock and socket. The access key of
  another service is in the OS credential store (service
  "stfu-ok-playlistservice-control", account "other-service-access-key";
  `OsPasswordEntries` in stfu-ok-os-secrets), never in a file or log.
- Which service (Q314 c): by default the one on this computer, read from its
  instance folder: `https://localhost:<port>` (port from
  `playlistservice.properties`, else 45892; a port given only as a start
  argument or environment variable is not seen), the key from `access-key`,
  the fingerprint of `tls/self-signed-certificate.pem` or of a given
  `tls.certificate` (a keystore is left to the system's trust). Or "anderer
  Dienst" with address, key and certificate, tested with the trust question
  as in stfu-ok (PS7b P5).
- State line: "läuft (Version x)", "läuft nicht" (the service's lock is
  free), "läuft, aber nicht erreichbar" (lock held, no answer); for another
  service only its answer. Read every 10 s while the window is shown.
  "Starten" (only on this computer, only while stopped) runs
  `java -jar <service JAR> --stfuok.playlistservice.folder=<folder>` as its
  own process; the JAR is the one in the settings, else
  `stfu-ok-playlistservice.jar` next to the program's JAR. "Stoppen" asks,
  then `POST /stop`. "Logverzeichnis öffnen" opens the service's `logs/`.
- "Beim Öffnen des Fensters starten, wenn er nicht läuft" (step PS11, DEC
  "Answers before PS11"; settings group "Playlistservice", off by default,
  `service.startWithWindow` in control.properties, disabled for "anderer
  Dienst"): the first time the window is shown after the program starts, a
  stopped service on this computer is started as by "Starten" (through the
  service manager when one is set up), a failure told the same way. Opening
  the window again from the tray starts nothing, so "Stoppen" holds; the
  hidden start with the login starts nothing until the window opens. Closing
  the window and "Beenden" never stop the service.
- A start argument `--stfuok.playlistservice.google.client-file=<file>` of the
  control program is handed on to a service it starts with `java -jar`
  (Q375 b), never to a service manager. Until phase G builds the client in,
  one command starts both from `target/release` (with the box ticked):
  `java -jar stfu-ok-playlistservice-control/target/release/stfu-ok-playlistservice-control.jar --stfuok.playlistservice.google.client-file=<client JSON>`;
  the control program finds the service JAR through its settings
  ("Programm des Playlistservice (JAR)"), as the two `target/release`
  folders differ.
- Tray (X8, Q271 a): icon with "Fenster öffnen", "Starten", "Stoppen",
  "Logverzeichnis öffnen", "Beenden". Closing the window keeps the program
  in the tray (said once); without a visible tray, or with "Kein
  Tray-Symbol sichtbar", closing asks between the background and quitting.
- Notices (Q318 a): every 60 s the tasks failed since the last check, one
  notice each (video, playlist, error), at most five, then "und N weitere";
  D-Bus on Linux, the tray on Windows and macOS (`stfu-ok-desktop-notifications`,
  moved out of stfu-ok-adapter-desktop). The first check only sets the start,
  a restart repeats nothing; an unreachable service gives one log line.
- "Mit der Anmeldung starten" (Q319 a, off by default, shows the system's
  state): Linux `~/.config/autostart/stfu-ok-playlistservice-control.desktop`,
  macOS `~/Library/LaunchAgents/ink.stroh.stfu-ok-playlistservice-control.plist`
  (RunAtLoad), Windows a shortcut in the Startup folder made by PowerShell;
  the command is the running Java (javaw on Windows) with the program's JAR
  and `--stfuok.control.hidden`. Not available when not run from a JAR.
- Texts from `i18n/playlistservice-control` (German, English; stored choice,
  else German on a German system, else English; switched live).
- Not here: setting the service up as an OS service and its question (PS9),
  packaging (PS10, G).
- Tests: models and views on headless JavaFX with `FakePlaylistServiceClient`,
  manual tickers and fake stores; `ControlProgramIT` starts the Spring
  context without the desktop. The window (a JavaFX Stage, 1000 x 700,
  centered, AC2c P5; `StageWindowHost`, close dialogs `ControlCloseDialogs`),
  the AWT tray and the notices are checked by hand:
  - [ ] Linux (KDE, GNOME): window opens; second start brings it back; tray
        icon and menu (GNOME without AppIndicator: no icon, closing asks);
        a failed task gives a D-Bus notice; autostart file works after login.
  - [ ] Windows 10/11: tray icon and menu, notice from the tray, Startup
        shortcut starts hidden after login.
  - [ ] macOS: tray icon in the menu bar, notice in the Notification Center,
        LaunchAgent starts it after login.

## Keyboard control (steps KB1-KB3)

[docs/analysis/12-shortcuts.md](docs/analysis/12-shortcuts.md) lists every
command of every window with its shortcut: Ctrl+letter (Cmd on the macOS
desktop), the same in the JavaFX windows and in the later console view, plus
Enter, Esc, Del, F2, F5, F6-F8, F10 and the arrows.

KB2 made the main window work by keyboard:
- The menu is regrouped into Datei, Kanal, Templates, Uploads and
  Hilfe / Support; every command of the run controls has an entry, a
  start/stop pair is one entry whose text follows the state (Strg+U the
  queue, Strg+G the AutoUploader). The menu writes the keys in the UI's
  language ("Strg+E", "Entf"), on macOS with JavaFX's symbols
  (`keys/MenuKeys`); Einstellungen is Cmd+, on macOS.
- F10 opens "Datei" on every system; F6, F7, F8 and Strg+PageDown/PageUp
  switch the tabs, also from the queue list and the archive table.
- The focused queue entry: Enter opens "Aktionen", F2 edits, Del removes,
  Strg+Up/Down moves it. Del in the archive deletes the selected videos.
- Esc leaves the speed limit field first (`keys/EscapeLeavesTextFields`),
  then cancels a waiting shutdown.
- The run controls show "Am Ende" as a group of its own.

The menu entries reach the run controls through the included controllers
(main.fxml -> queue.fxml -> run-control.fxml, `RunControlController.attach`),
so a button and its entry do the same.

KB3 made every other window work by keyboard. The module `stfu-ok-ui-keys`
(JavaFX only, used by stfu-ok, the playlist service window and the control
program) holds the helpers:
- A button's key is written in its FXML: `<properties shortcut="Shortcut+S"/>`,
  several with a comma; `shortcutFor="<fx:id of a list>"` when several lists
  of a window share keys (the templates window), `shortcutMac` for another key
  on macOS. `WindowKeys.install(scene, locale)` fires a button on its key while
  it is enabled and shown, names the keys in its tooltip ("Speichern (Strg+S)"),
  lets Esc leave a text field first, passes Enter and Esc on from a list, and
  switches tabs with Strg+PageDown/PageUp. The keys that change a list (Del,
  Strg+L, Strg+Up/Down, F2) do nothing while a text field has the focus.
- The templates window and the playlist service window have a menu bar whose
  entries press the window's buttons (`MenuEntries`: `fires`, `shows`,
  `closes` in the FXML).
- The yes/no questions that are hard to undo answer "Nein" on Enter and Esc
  (`Questions`, DEC Q341 a).
- "Hilfe / Support > Tastenkürzel" (F1) shows every window's keys, read from
  `stfu-ok-adapter-ui/src/main/resources/ui/shortcuts.txt`; `ShortcutOverviewTest`
  checks that this list and the views agree.

## Tray icon, closing the main window, window sizes (step KB4)

- The main window and the templates window open maximized (the main window
  where the window system can; un-maximized it has the size limited to the
  screen, DEC R1).
- stfu-ok shows one tray icon from the start (DEC X8, Q345 a): "Fenster
  anzeigen", "Alles starten / stoppen", "Warteschlange starten / stoppen",
  "AutoUploader starten / stoppen" (texts follow the run state) and "Beenden"
  (asks while uploads run, like "Datei > Beenden"); a click shows the window.
  `MainShell` (stfu-ok-adapter-ui) runs it, on the shared `AppTray` and
  `CloseBehaviour` of stfu-ok-desktop-tray, which the control program uses too.
- Closing the main window: with a visible tray icon it hides and the app goes
  on (a hint the first time); without one it asks "Im Hintergrund
  weiterlaufen" / "Beenden" / "Abbrechen" (DEC Q271 a). "Without one" is
  no tray that shows an icon (GNOME without an extension; since BUG1a see
  "Tray icon on Linux as a StatusNotifierItem (steps BUG1a, BUG1b)") or the
  setting "Kein Tray-Symbol sichtbar" (Einstellungen > Oberfläche) for
  desktops that report a tray but show no icon (for example KDE Plasma 6.6,
  see "Desktop notifications"). The setting is stored with the UI settings
  (key `ui.noVisibleTray`) and takes effect at once.
- Checked by hand only (AWT trays cannot run in the headless tests): the icon,
  its menu and the notifications on it.

## Tray icon on Linux as a StatusNotifierItem (steps BUG1a, BUG1b)

- Why (BUG1, docs/test-lists/BUG1.md): KDE Plasma shows AWT's XEmbed tray icon
  only through its xembedsniproxy, and in a Wayland session no click reaches
  AWT, so the icon did nothing. DEC Q371 (a): on Linux the tray is an own
  StatusNotifierItem (KDE's specification) on the session bus, through the
  app's dbus-java 5.2.2.
- `SniAppTray` (stfu-ok-desktop-tray): its own bus connection, the name
  `org.kde.StatusNotifierItem-<pid>-<n>`, the object `/StatusNotifierItem`,
  registered at `org.kde.StatusNotifierWatcher`; Category, Id ("stfu-ok",
  "stfu-ok-playlistservice-control"), Title and ToolTip, Status, the app icon
  in five sizes. One left click opens the window. When Plasma's panel restarts,
  the item registers at the new watcher. It is used only where the watcher
  says a host is registered (Plasma on Wayland and X11, GNOME with the
  AppIndicator extension, Xfce, Cinnamon, MATE, LXQt with their
  StatusNotifier support).
- `SystemAppTray` picks the tray at the start: on Linux the StatusNotifierItem
  where a host shows it, else the AWT tray where AWT has one (Windows, macOS,
  Linux with an XEmbed tray), else none; then closing asks (KB4). Both
  programs use it; the control program now asks on closing when no icon could
  be shown (before: when `SystemTray.isSupported()` was false). Notices stay
  on the AWT icon (Windows, macOS) and on D-Bus (Linux).
- The menu (step BUG1b): the item's `Menu` property names the object
  `/MenuBar` with `com.canonical.dbusmenu` (protocol version 3), on the same
  connection; Plasma draws the menu itself on a right click. Its entries are
  the ones both programs already hand to `AppTray.install` (stfu-ok: Q345;
  the control program: "Fenster öffnen", "Starten", "Stoppen",
  "Logverzeichnis öffnen", "Beenden"), with the ids 1, 2, ... in order,
  `label` (a "_" doubled, as a single one marks the access key), `enabled`
  and `visible`. `GetLayout` builds them from the menu function each time,
  "clicked" (also in `EventGroup`) runs the entry, other events and unknown
  ids do nothing; `refreshMenu` raises the revision and sends `LayoutUpdated`,
  so the start and stop entries follow the run state. dbus-java reads a
  tuple's D-Bus types from its type arguments, so the reply tuples
  (`LayoutReply`, `AboutToShowGroupReply`) are generic.
  Not covered: an app that starts before Plasma's panel (autostart at login)
  finds no watcher and does not wait for one (BUG1a P9).
- Tests: `SniAppTrayIT` (a private embedded D-Bus daemon with a fake watcher
  and host that also reads and clicks the menu; Linux only, as the D-Bus tests
  in CI), `SystemAppTrayTest`, `ControlShellTest`. By hand (owner, Plasma 6.8
  Wayland): both programs show their icon, one left click shows the window,
  a right click shows the menu and its entries work, after
  `plasmashell --replace` the icon comes back.

## Accessibility (phase AC)

[docs/analysis/16-accessibility.md](docs/analysis/16-accessibility.md) holds the requirements: WCAG 2.2 level AA as it
applies to desktop software (DEC Q347 a), each criterion with what it means here and the step that does it (AC2-AC6),
and the known limits (no screen reader bridge in JavaFX on Linux, DEC Q348 a). AC2 checked the facts (section 2a:
the main window's JFXPanel hides its content from screen readers, confirmed with Narrator; DEC Q353 b moves it and
the control program to JavaFX Stages in AC2b and AC2c) and added an audit:
`AccessibilityAudit` (test sources of stfu-ok-adapter-ui) lists controls without a spoken name, fields without a label,
text under 4.5:1 and too small buttons; `AccessibilityReportTest` runs it over every view and writes
`target/accessibility-audit.md` (copied to docs/analysis/16b-accessibility-audit.md). AC3 named and labelled
every control (section 2b of the analysis): `AccessibleViews.prepare` (stfu-ok-ui-keys), called for every loaded view
and component, ties a label to its field (`<properties labelFor="id"/>`, also for a field defined later) and makes
a tooltip the control's help; `AccessibleHelp.showNote` makes a count or an error under a field its help; symbol
buttons have names from `a11y.*` keys. Tests over every view of both programs fail on a control without a name, a
field without a label or a tooltip that is not help; `SensoryWordsTest` keeps place and colour words out of the
texts. Known limits of JavaFX 27: no window language for screen readers (DEC Q354 a) and no announcements of
status changes (DEC Q355 a; the upload events come as desktop notifications where turned on). AC4 (section 2c):
every colour is named in the palettes of stfu-ok-ui-keys (`ui/palette/light.css`, `high-contrast.css`), which
`Palettes.install` puts on every window of a program, following Windows' high contrast live (`Palettes.forSystem`);
`ColourLiteralsTest` keeps colour values out of the other stylesheets and views. The light palette gives borders,
boxes and the focus ring 3:1; buttons are at least 24 pixels wide. `Reflow.install` puts every window's content into
a ScrollPane (no cut text at 200 %) and keeps the focused control in view (`FocusInView`); tooltips stay while pointed
at and close with Esc. The audit checks contrast, borders, focus, sizes and cut texts in every view of both programs.
AC4b (section 2d): "Darstellung" ("Wie das System", "Hell", "Dunkel", "Hoher Kontrast") in both programs' settings,
stored as `ui.appearance`; `Palettes.forChoice` picks the palette (Windows' high contrast wins) and follows the
choice and the system's light or dark live; `dark.css` and `high-contrast-own.css` pass the same checks.
AC5 (docs/test-lists/AC5.md): the screen reader check by hand. K1: a button showing only one letter counts as unnamed
in the audit. K2 (owner's first run, Windows 11): JavaFX's button for a menu of the menu bar gives no text to a screen
reader, so `AccessibleViews.prepare` binds each one's accessible text to its menu's text. The full run with a signed-in
channel is part of the big Windows check CS7 with the mock JAR (DEC Q378).
BUG3a (docs/test-lists/BUG3a.md; BUG3 found F10 still read as "Menu"): a menu's popup is a Menu element for Windows,
and JavaFX gives it no name; `AccessibleViews.prepare` also names every shown popup whose entries belong to a menu
(sub menus too) with that menu's text (DEC Q379 a). JavaFX 27 raises no menu-opened events on Windows, and a focus
change in the pulse a popup opens never reaches Windows. So every popup of a menu bar that opens with the keyboard
gets its focus one pulse later (DEC Q382 b, Q383 a): the main window's F10 (`FirstMenu.open`, stfu-ok-ui-keys) and the
arrow key right to the next menu on the entry Down reaches (a separator skipped, a disabled entry not, Q384 a), a sub
menu again on the first entry JavaFX chose, through its named list. A menu opened with the mouse is not changed (the
last press in the window or a popup decides). `MenuNamesWindowsIT` (stfu-ok-adapter-ui, Windows CI only) records the UI
Automation focus events with `uia/record.ps1` (PowerShell compiles a small C# recorder, `Add-Type`) and checks that
they land inside a Menu named "File", "Channel" or "Mail sending" (DEC Q380 a, Q381 a).
BUG5a (docs/test-lists/BUG5.md; CS7 found the settings taller than the screen at 100 %, the shortcuts and "Neue
Funktionen" at 200 %): `FitToScreen.install` (stfu-ok-ui-keys, next to Reflow in both programs) makes every window no
larger than the usable area of its screen when it is shown (`Screen.getScreensForRectangle`, `visualBounds`) and
moves it onto that area, title bar included; dialogs (DialogPane) size themselves and are left alone. The main view no
longer asks for 720 px: the queue and the watched paths keep room for 2 entries, the videos not to upload for 5 rows,
and they shrink to that before the window scrolls, so a maximized window at 200 % on a 1920 x 1080 screen does not
scroll vertically (DEC Q388 a; at 640 px wide the run controls and the archive table still need a horizontal scroll
bar, as before).
AC7 (docs/test-lists/AC7.md, DEC Q397): the release notes are Markdown files in the repository, shown in a read-only
RichTextFX area (`NotesArea`) in the palettes' colours (`-stfu-notes-*`, release-notes.css, sizes in em); Tab and
Shift+Tab leave it, Enter opens the link the caret is in and else reaches the dialog's default button. RichTextFX
gives UI Automation nothing to read, so "Neue Funktionen" still opens on "Schließen", and "Im Browser öffnen" (Shift+Tab
from "Schließen") opens the same file on GitHub in the system browser, where a screen reader reads it
(`MockWindowsSmokeIT` checks that button's name on Windows). The mock shows sample notes with every element
(`stfu-ok-mock/src/main/resources/mock-release-notes/`).
BUG6 (docs/test-lists/BUG6.md, DEC "Answers to the BUG6 questions"): as in the old app, the main window cannot be used
while a window opened from it is open. "Neue Funktionen", "Update verfügbar" and "Tastenkürzel" are window-modal now
like the other dialogs; the start steps run once the main window shows, so the notes and the offer at start are modal
over it. "Playlistservice" stays a window of its own (the playlist service program's window, Q272 a). The check box
of a tick in "Prozesse wählen" is named by its row, as its cell (Q405 a). The notes area answers UI Automation as a read-only text area
(role TEXT_AREA, its text, selection and caret), named by the heading tied to it (Q406 a); before, Windows got it as a
nameless Pane.
RN3 (docs/test-lists/RN3.md, DEC "Answers to the RN1 questions"): the names users meet say stfu-ok. The config keys are
`stfuok.*` and the environment variables `STFUOK_*`; the database is `stfu-ok.db` with backups
`stfu-ok-<UTC time>-v<n>.db`, the mock's `stfu-ok-mock.db`; threads and pools are `stfu-ok-*`. Texts, the notification
tray's tooltip and the notifications' app name write "STFU-OK"; file, folder, JAR and program names stay lowercase. On Windows, `MockWindowsSmokeIT` closes the
notes from the start first, then checks in every window that one Tab reaches a named control in UI Automation.

## Run modes

`main` forwards all command line arguments unchanged to Spring Boot
(non-web). `RunModeResolver` derives the run mode from them; there is only
`DESKTOP` for now, which opens the main window (see "Desktop UI"). Later modes
(automated CLI, interactive CLI, background) decide which inbound adapters
start (spec/10 rule 2).

## Project documents

- [docs/PLAN.md](docs/PLAN.md): steps and progress
- [docs/DECISIONS.md](docs/DECISIONS.md): decisions of the owner
- [docs/analysis/](docs/analysis/): analysis of the old app and the architecture proposal
- [docs/SPEC-CHANGES.md](docs/SPEC-CHANGES.md), [docs/QUESTIONS.md](docs/QUESTIONS.md)

## Running

Since F1b the app starts outside the tests (packaging and launchers come
in G). For a try without touching your own data, start the built JAR with
a throwaway database:

```bash
mvn -q install -DskipTests
```

```bash
java --enable-native-access=ALL-UNNAMED -jar stfu-ok-app/target/release/stfu-ok.jar --stfuok.database.file=/tmp/stfu-try/stfu-ok.db --logging.file.path=/tmp/stfu-try/logs
```

Since CS7a1 the runnable JAR has the classifier "exec" (`stfu-ok-app-0.0.1-SNAPSHOT-exec.jar`, the plain JAR stays the
module's artifact) and is copied as `stfu-ok-app/target/release/stfu-ok.jar` (as the playlist service programs, PS10).

### The mock JAR (step CS7a1)

`mvn package` also builds `stfu-ok-mock/target/release/stfu-ok-mock.jar` (DEC Q376, Q389 a, Q391): stfu-ok with fakes
instead of Google, for checks by hand without a YouTube sign-in. It is never part of a release (phase G packages only
stfu-ok-app; `MockArchitectureTest` and stfu-ok-app's `ReleaseJarIT` keep it and the testkit out).

```bash
java --enable-native-access=ALL-UNNAMED -jar stfu-ok-mock/target/release/stfu-ok-mock.jar
```

| | `stfu-ok.jar` | `stfu-ok-mock.jar` |
|---|---|---|
| YouTube and Gmail | Google's adapter | fakes: nothing leaves the computer |
| Channel | your own, after "Anmelden" | "stfu-ok Testkanal (Mock)", signed in from the start (also the mail, "test@example.invalid"); signing out and in works without a browser |
| Upload | to YouTube | about 10 s per video with its progress, then a made-up id ("mock-1", ...) |
| Playlists, categories | from YouTube | "Testplaylist 1" to "3"; "Gaming", "Bildung", "Unterhaltung"; "Deutsch", "Englisch" |
| Mail notifications | through Gmail | only written to the log |
| Data | `stfu-ok/stfu-ok.db` in the app data folder | `stfu-ok-mock/stfu-ok-mock.db` beside it (its own lock, logs and extra JARs); `--stfuok.database.file=` chooses another |
| Credentials | OS secure storage | in memory only |
| Window titles | as they are | end with " (Mock)" |

### The playlist service mock JAR (step CS7a3)

`mvn package` also builds `stfu-ok-playlistservice-mock/target/release/stfu-ok-playlistservice-mock.jar` (DEC Q392 a,
docs/test-lists/CS7a3.md): STFU-OK Playlistservice with a fake YouTube, built as its full-app ITs build it
(`PlaylistService.application(MockServiceConfiguration::class.java)`, `@Primary` `MockYouTube`). Nothing leaves the
computer, and it is never part of a release (`MockArchitectureTest`, the service's `ReleaseJarIT`).

- The test channel "stfu-ok Testkanal (Mock)" (the same id as in stfu-ok's mock) is linked at the first start, with
  "Testplaylist 1" to "3"; every video id is known, and a task "Sofort" runs at once.
- Its own instance folder `stfu-ok-playlistservice-mock` beside the real service's (database, token file, log,
  settings, lock); `--stfuok.playlistservice.folder=` chooses another. The tokens stay in that folder's token file,
  never in the OS secure storage. Made-up Google client data, so it needs none. It never asks to set itself up as a
  user or system service.
- How to use it: in the control program's settings "Der Playlistservice auf diesem Computer" with the mock's folder
  and this JAR (the control program then starts and stops it), or started by hand
  (`java -jar stfu-ok-playlistservice-mock.jar`) and connected as "Ein anderer Playlistservice" with its address and
  access key, in the control program or in stfu-ok (also the mock). The JAR has no JavaFX, so it runs on Windows as it
  is.
- A limit (CS7a3 P7 a): "Kanal hinzufügen" in the playlist service window does Google's sign-in in the browser on the
  window's side, which the mock cannot replace; with the made-up client id Google shows an error page. Use the test
  channel, which is there from the start.

### The Windows test JARs (step CS7a2)

For checks by hand on Windows, built on Linux (DEC Q390 a, docs/test-lists/CS7a2.md):

```bash
./scripts/windows-test-jars.sh
```

It writes `stfu-ok-app/target/release/stfu-ok-windows-test.jar`, `stfu-ok-mock/target/release/stfu-ok-mock-windows-test.jar`
and `stfu-ok-playlistservice-control/target/release/stfu-ok-playlistservice-control-windows-test.jar`, with JavaFX for
Windows (profile `windows-test`, which only renames the release copies; the normal ones are never overwritten). Copy
them to the Windows machine and start each with `java --enable-native-access=ALL-UNNAMED -jar <file>`; Java 25 is all it
needs. OpenJFX picks its platform JARs by the operating system Maven sees, so the script runs the packaging with
`"-Dos.name=Windows 11" -Dos.arch=amd64` (OpenJFX's `-Djavafx.platform=win` fails with Maven 3.10), without the unit
tests; only `WindowsTestJarIT` runs, inside Maven's JVM (`-DforkCount=0`: with the Windows name Maven would start a
test JVM through `cmd.exe`), and looks into each JAR (JavaFX's `-win` JARs, none for Linux or macOS, the start class).
The Linux CI job runs the script too.

`StfuOkMockApplication` scans stfu-ok as stfu-ok-app does, without `GoogleConfiguration` and `CredentialConfiguration`,
and adds `MockGoogleConfiguration` (`InstantAuthorization`, `TimedUploadPort`, `MockPlaylistSource`, `LoggedMail`,
`InMemoryCredentialStore`); `MockStart` signs in at the start, `MockData` chooses the data folder, `MockTitles` marks
the windows. The account wiring moved from `GoogleConfiguration` to `AccountConfiguration` for it.

### The big Windows check, made sure (step CS7b)

The checklist of the one Windows session with the three mock and Windows test JARs is in docs/test-lists/CS7b.md
("The checklist"); each item names the test that showed it working, or why it stays by hand. On every system:
`MockWindowsIT` (signed in, every window opens from its menu entry with its title), `MockUploadIT` (an upload ends
finished with the taskbar progress), `ControlWithServiceMockIT` (the control program with the service mock's JAR as its
own process: "läuft", the test channel's playlists, a task done). On the Windows CI runner only, in the step "windows
smoke" (failsafe execution `windows-smoke`, real windows, not in the default `verify`): `MockWindowsSmokeIT` and
`ControlWindowsSmokeIT` read each window's title and its focused control's name over UI Automation
(`uia/focused-window.ps1`); `MockLegacyCSharpIT` runs a C# template in the mock with Roslyn 1.3.2 from NuGet
(`HostFixture`, shared as stfu-ok-adapter-legacy-csharp's test JAR). The smoke pass found that no list or table had a
spoken name (DEC Q396 a): JavaFX on Windows takes a tied label as the name only of a text field or a combo box, so
`AccessibleViews` gives a list or table its label's text, the others have their own a11y text, the audit
(`AccessibilityAudit`) asks a name of every list and table, a table row is read by its cells' texts
(`CellsNamedRow`), a program's tick by its row (`RowNamedCheckBoxCell`), and the release notes open on
"Schließen": Windows' UI Automation cannot read the notes (Q397; AC7 adds "Im Browser öffnen", see Accessibility).
To run that step by hand on Windows:

```bash
mvn -B install -DskipTests -DskipITs -pl stfu-ok-mock,stfu-ok-playlistservice-control -am
```

```bash
mvn -B failsafe:integration-test@windows-smoke failsafe:verify@windows-smoke -pl stfu-ok-mock,stfu-ok-playlistservice-control
```

Seen on this Linux machine (KDE Plasma, Wayland, 125 %): the context
starts in about 3.5 s, the main window "Strohis Toolset For Uploads - On
Kotlin" opens at 1024 x 720, and closing it ends the JVM with exit code 0
within half a second. Not checked yet on Windows or macOS. On a screen
whose usable area is smaller, the window opens at that size (DEC R1).
On X11 (XWayland too) Java guesses the frame border of its first window
before the window manager reports it; depending on timing the window then
keeps the guessed content size and comes out a few pixels smaller (790 x
598 instead of 800 x 600 under KWin). `InitialBoundsTest` checks the
requested bounds exactly, `StageHostIT` only that the window fits (DEC R2).

Display scale on Linux: until AC2c the Swing host needed `FxScale`, because
Swing knows only whole scales there and `JFXPanel` failed with JavaFX's
fractional one. A JavaFX Stage scales by itself, fractional scales from
`Xft.dpi` included, so `FxScale` is gone with the Swing host (AC2c P6).

### Production scheduler and path rules (step F1b)

- `CoreExecutorScheduler` (`stfu-ok-adapter-system`, DEC L1) is the
  production `SchedulerPort`: one daemon timer thread `stfu-ok-scheduler`
  waits for the delays and hands each due task to the core executor
  (`stfu-ok-core`, DEC Q31h). A task cancelled while it waits there does not
  run. On close (end of the app, before the core executor) waiting tasks
  are dropped and new ones ignored; a task due after the core executor
  stopped is dropped and logged once at WARNING.
- `SchedulerContract` (testkit, DEC L2) runs against the test fake and the
  production scheduler (real time, delays of 20-120 ms).
- `PathRules.forOsName` (DEC L3): Windows names give the Windows rules
  (case-insensitive, `\` and `/`), "Mac" names the macOS rules
  (case-insensitive, `/`), every other system the Linux rules.
- `ProductionStartupIT` starts the context without the test fakes (DEC
  L4); in the other ITs the fake scheduler and path rules are `@Primary`.
