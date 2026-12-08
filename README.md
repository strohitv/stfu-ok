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
