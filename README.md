# STFU-OK

Kotlin rewrite of "Strohis Toolset Für Uploads", a desktop YouTube uploader
with a template engine for user scripts and an AutoUploader that watches
directories. The old C#/.NET source is kept locally as a read-only reference
(`legacy-csharp/`, not in git).

Status: build skeleton (step B1 of [docs/PLAN.md](docs/PLAN.md)). No
features yet.

## Requirements

- JDK 25 (LTS). Check with `mvn -v`: it must report Java version 25.
- Maven, installed on the machine (no Maven wrapper). Tested with 3.10.2.

## Build and test

| Command | Runs |
|---|---|
| `mvn test` | unit tests (Surefire) |
| `mvn verify` | unit tests and integration tests (`*IT`, Failsafe) |

Integration tests are classes whose name ends in `IT`. The full separation
and the CI workflow follow in step B4.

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
| JavaFX (controls, fxml, swing) | 27.0.1.1 | FXML loaded, JFXPanel inside a Swing JFrame works |
| RichTextFX | 0.11.7 | CodeArea created on the FX thread |
| Kotlin scripting host (`kotlin-scripting-jvm-host`) | 2.5.0 | script evaluated (first run about 1.6 s) |
| sqlite-jdbc | 3.54.1.0 | WAL and foreign keys enabled on a file database |
| Flyway (Boot-managed) | 12.11.0 | migration applied on SQLite |
| PostgreSQL driver (Boot-managed) | 42.7.14 | driver loads (no server in the spike) |
| google-api-services-youtube | v3-rev20261204-2.9.3 | client and videos.insert request built (no network) |
| google-api-services-gmail | v1-rev20261106-2.9.2 | client built |
| google-api-client | 2.9.3 | ok |
| google-oauth-client-jetty | 1.39.0 | LocalServerReceiver class loads (brings Jetty, allowed by DEC Q4) |
| io.methvin:directory-watcher | 0.19.1 | event received on Linux (uses the JDK watcher there; FSEvents path only on macOS) |
| dbus-java (core, native-unixsocket transport) | 5.2.2 | connected to the session bus |
| Angus Mail (Jakarta Mail) | 2.0.5 | MIME message with UTF-8 subject written |
| TwelveMonkeys imageio-webp | 3.15.3 | WebP reader registered |
| ArchUnit | 1.5.1 | classes imported |
| TestFX | 4.0.18 | not checked yet (UI slice) |
| java-keyring | 1.0.4 | FAILED here: "No available keyring backend found" on this Linux desktop; last release 2023-08 (DEC Q11 asked to check maintenance; step E2 decides) |

Also observed: `java.awt.Taskbar` is not supported on this Linux desktop
(as expected, DEC Q13 plans a D-Bus adapter); JNA 5.16.0 and jna-platform
5.13.0 arrive together through directory-watcher and java-keyring and must
be aligned when those slices add them (dependency convergence, spec/05).

## Modules

| Module | Content |
|---|---|
| `stfu-core` | domain, use cases and ports; depends on no framework |
| `stfu-testkit` | fakes of the outbound ports, contract test bases, headless test client |
| `stfu-app` | Spring Boot application (non-web): wiring, run modes, main entry |

Adapter and UI modules are added by the steps that need them (see
[docs/analysis/09-architecture.md](docs/analysis/09-architecture.md)
section 2.4).

## Project documents

- [docs/PLAN.md](docs/PLAN.md): steps and progress
- [docs/DECISIONS.md](docs/DECISIONS.md): decisions of the owner
- [docs/analysis/](docs/analysis/): analysis of the old app and the architecture proposal
- [docs/SPEC-CHANGES.md](docs/SPEC-CHANGES.md), [docs/QUESTIONS.md](docs/QUESTIONS.md)

## Running

Not yet runnable as a desktop app. Packaging, run scripts and launchers
come in later steps.
