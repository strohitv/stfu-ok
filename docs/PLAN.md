# Plan
Legend: [ ] open, [x] done, [!] blocked (see docs/QUESTIONS.md).
A step needs all its "Depends" steps done. "Read" lists the only files to read.

## Phase A: Analysis (no application code; output goes to docs/analysis/)

- [ ] **A1 Features, classes, dependencies**
  Depends: none | Read: spec/02-context.md, spec/03-goal.md
  - [ ] docs/analysis/01-features.md: inventory of features, classes, external dependencies
  - [ ] list command line arguments, startup parameters and unattended modes of the old app
  - [ ] list TODO/FIXME comments and known problems in the code

- [ ] **A2 UI inventory and function-to-port table**
  Depends: A1 | Read: spec/04-technical-requirements.md
  - [ ] docs/analysis/02-ui.md: every window, dialog and reusable UI part, each with a proposed FXML view or custom component
  - [ ] table of every function the UI triggers and the inbound port that should serve it

- [ ] **A3 YouTube operations and account handling of the old app**
  Depends: A1 | Read: spec/05-youtube-api.md, spec/06-accounts.md
  - [ ] docs/analysis/03-youtube-old.md: every API operation (endpoint, method, fields, scopes, retries, errors, quota tricks, workarounds) with the matching Google client library call and what the library does not cover
  - [ ] authorization flow, token storage, expiry handling, how templates relate to the account

- [ ] **A4 Upload resume behavior of the old app**
  Depends: A1 | Read: spec/05-youtube-api.md (Resuming section)
  - [ ] docs/analysis/04-resume-old.md: what is stored and where, when it resumes (network failure, pause, restart), how changed files and expired sessions are detected, how duplicate videos are avoided, known problems

- [ ] **A5 AutoUploader, template selection, taskbar of the old app**
  Depends: A1 | Read: spec/07-autouploader.md, spec/08-taskbar.md
  - [ ] docs/analysis/05-autouploader-old.md: monitoring mechanism, events and filters, video recognition, write-access check, duplicate handling, periodic rescans, error handling, which information scripts receive
  - [ ] how a template is chosen for a file today, if at all
  - [ ] how the old app shows taskbar progress, if it does

- [ ] **A6 Data and German texts**
  Depends: A1 | Read: spec/11-data-storage.md, spec/12-i18n.md
  - [ ] docs/analysis/06-data-and-texts.md: inventory of all JSON data with a proposed relational schema (accounts, templates, AutoUploader entries, processed files, resume state)
  - [ ] inventory of all user-visible German texts with a proposed key scheme

- [ ] **A7 Architecture proposal and open questions**
  Depends: A1-A6 | Read: spec/04, 09, 10, 14, 16 and docs/analysis/*
  Gate: stop
  - [ ] docs/analysis/07-architecture.md: .NET to JVM mapping, package and Maven module split, run mode concept, test strategy (unit versus integration in Maven), risks
  - [ ] first draft test lists for B2 and B3
  - [ ] docs/QUESTIONS.md: all open questions from the spec (account versus channel, template selection rule, no-match behavior, safety-rescan misses, language default, license, CLI and remote-control questions, OAuth without browser, remote file browsing)

## Phase B: Skeleton

- [ ] **B1 Repository and build skeleton**
  Depends: A7 and its questions answered | Read: spec/04, spec/13-packaging.md, docs/analysis/07-architecture.md
  - [ ] .gitattributes (LF for sources and shell scripts, CRLF for .bat, binary markers)
  - [ ] README skeleton, Maven parent and modules from A7, versions verified and recorded in DECISIONS.md
  - [ ] LICENSE only if DECISIONS.md names one

- [ ] **B2 Walking skeleton**
  Depends: B1 | Read: spec/04, spec/10-future-cli.md (rule 2), spec/14-tdd-method.md | Gate: test list
  - [ ] acceptance test: one trivial use case through an inbound port with an in-memory outbound adapter
  - [ ] run mode concept (desktop only) and a main entry that forwards all arguments

- [ ] **B3 Architecture tests**
  Depends: B2 | Read: spec/04, spec/09 (rules 2, 14), spec/10 (rule 15)
  - [ ] one rule per cycle: core free of frameworks; controllers only use inbound ports and view models; no UI types in ports; no console types in core; YouTube library types only in the YouTube adapter; no static holder of the current account

- [ ] **B4 CI and test separation**
  Depends: B2 | Read: spec/13-packaging.md, spec/14-tdd-method.md
  - [ ] Maven: unit tests (Surefire) separate from integration tests (Failsafe or profile)
  - [ ] CI workflow file running unit tests on Windows, Linux, macOS (workflow file only)

- [ ] **B5 Headless startup and test adapter**
  Depends: B2 | Read: spec/09 (rule 14), spec/10 (rule 2)
  - [ ] display-less startup test (java.awt.headless=true, fake outbound adapters)
  - [ ] test-only headless inbound adapter that drives use cases and follows events

## Phase C: Core (fakes only, no real I/O)

- [ ] **C1 Account model and single-account policy**
  Depends: B3 | Read: spec/06-accounts.md
  - [ ] Account with identifier, single-account policy in exactly one component
  - [ ] templates and queue entries carry the account identifier
  - [ ] test fixtures with TWO fake accounts

- [ ] **C2 Results, errors, events, caller context**
  Depends: B3 | Read: spec/09 (rules 2-4, 6, 8, 9), spec/10 (rules 5, 9)
  - [ ] result and error types with stable codes, categories and message keys
  - [ ] event port: several subscribers, ordered per entity, snapshot query, throttled progress
  - [ ] caller context and permission tags enforced in one place

- [ ] **C3 Queue and states**
  Depends: C1, C2 | Read: spec/05 (resume states), spec/09 (rules 4, 7) | Gate: test list
  - [ ] queue entry states (uploading, interrupted and resumable, needs attention, ...)
  - [ ] versions for optimistic concurrency, idempotent queueing, filtered and paged queries
  - [ ] explicit commands: pause, continue, cancel, retry, skip

- [ ] **C4 Templates and template selection**
  Depends: C1 | Read: spec/07 (Template selection), docs/analysis/05, docs/DECISIONS.md | Gate: test list
  - [ ] deterministic selection with defined tie-breaking, following the decided rule
  - [ ] no-match behavior as decided, owning account derived from the template

- [ ] **C5 AutoUploader scan and readiness**
  Depends: C3, C4 | Read: spec/07, docs/analysis/05 | Gate: test list
  - [ ] one scan routine, initial scan, debouncing, readiness and stability check
  - [ ] ignore patterns, duplicate protection, renamed, moved, modified and deleted files

- [ ] **C6 Directory modes and safety rescan**
  Depends: C5 | Read: spec/07 (Fallback, Safety rescan) | Gate: test list
  - [ ] per-directory mode state machine (native, polling, unavailable) and retry of native
  - [ ] safety rescan: interval, off switch, overflow trigger, staggering, one scan per directory at a time, miss counter and warning

- [ ] **C7 Upload orchestration and resume**
  Depends: C3 | Read: spec/05 (Uploads, Resuming), spec/06 (rules 7, 8), docs/analysis/04 | Gate: test list
  - [ ] processing with a fake upload port, resume handle persisted via port
  - [ ] changed file or expired session restarts cleanly, finished-but-result-lost completes the entry
  - [ ] retry with backoff, pause and continue, failure isolation between two accounts

- [ ] **C8 Script metadata use case**
  Depends: C5 | Read: spec/07 (Metadata via scripts), docs/analysis/05
  - [ ] script execution port contract, timeout, failing script marks entry as needing attention
  - [ ] scripts receive only the defined information and never credentials

- [ ] **C9 Taskbar progress service**
  Depends: C2, C7 | Read: spec/08-taskbar.md
  - [ ] overall progress, states, throttling, clearing, tested with a fake port

## Phase D: Persistence

- [ ] **D1 SQLite and Flyway**
  Depends: C3 | Read: spec/11-data-storage.md, spec/06 (rule 5), docs/analysis/06 | Gate: test list
  - [ ] data access technology chosen and justified (record in DECISIONS.md)
  - [ ] schema v1 in db/migration/sqlite, repository contract tests, account scoping
  - [ ] resume state written in transactions, file-based check at startup, restart test, backup before migration

- [ ] **D2 PostgreSQL**
  Depends: D1 | Read: spec/11-data-storage.md
  - [ ] db/migration/postgresql with an equivalent schema, same contract tests via Testcontainers
  - [ ] database selection in config, clear connection errors, sample docker-compose.yml

- [ ] **D3 Export and settings**
  Depends: D1 | Read: spec/11-data-storage.md
  - [ ] JSON export without secrets and resume handles, settings storage
  - [ ] docs only: proposals for JSON import and SQLite to PostgreSQL move

## Phase E: Adapters

- [ ] **E1 Kotlin script runtime**
  Depends: C8 | Read: spec/04 (Scripting), docs/analysis/05 | Gate: test list
  - [ ] script definition, built-in helper functions, compile cache, timeout, compile errors, sandbox approach documented

- [ ] **E2 Credential store**
  Depends: C1 | Read: spec/06 (rule 4)
  - [ ] port contract, OS secure storage adapter, encrypted file fallback, clear message when unavailable

- [ ] **E3 YouTube authorization**
  Depends: E2 | Read: spec/05 (Library, Authorization, Errors, Network, Dependencies) | Gate: test list
  - [ ] library setup and dependency convergence with Spring Boot, pinned versions
  - [ ] desktop OAuth flow, DataStore backed by the credential port, error mapping, proxy and timeouts

- [ ] **E4 YouTube upload**
  Depends: E3, C7 | Read: spec/05 (Uploads), docs/analysis/03 | Gate: test list
  - [ ] upload with every field the old app sets, progress mapping, mock transport tests

- [ ] **E5 YouTube resume**
  Depends: E4 | Read: spec/05 (Resuming), docs/analysis/04 | Gate: test list
  - [ ] opaque resume handle, status check and continuation, restart cases, finished-on-server detection

- [ ] **E6 Polling directory source**
  Depends: C6 | Read: spec/07 (Architecture, Tests)
  - [ ] polling adapter, directory monitoring port contract tests with real temporary directories

- [ ] **E7 Native directory sources**
  Depends: E6 | Read: spec/07 (Native mechanisms) | Gate: test list
  - [ ] per-OS behavior verified (not assumed), recursive watching, selection and fallback component
  - [ ] wrapper that drops events proving the safety rescan end to end

- [ ] **E8 Taskbar adapters**
  Depends: C9 | Read: spec/08-taskbar.md | Gate: test list
  - [ ] Windows, macOS, Linux and no-op adapters, contract tests, manual verification checklist in README

## Phase F: UI

- [ ] **F1 UI foundation**
  Depends: B5, D3 | Read: spec/04 (UI), spec/12-i18n.md
  - [ ] Swing host with JFXPanel, FXMLLoader with Spring controller factory, ResourceBundle message source
  - [ ] i18n quality checks (missing keys, FXML text, load every view with a test locale)

- [ ] **F2 Upload queue view and custom component**
  Depends: F1, C3 | Read: spec/04 (UI lists and components), docs/analysis/02 | Gate: test list
  - [ ] video upload item as fx:root component, view models, ListView cell factory, async thumbnails

- [ ] **F3 Sign-in and settings views**
  Depends: F1, E3 | Read: spec/06 (rule 12), spec/07 (UI)
  - [ ] account connection view, settings for polling, safety rescan, stability and ignore patterns

- [ ] **F4 AutoUploader management view**
  Depends: F1, C6 | Read: spec/07 (UI)
  - [ ] add, edit, remove, enable, assign templates, show monitoring mode and last file

- [ ] **F5 Template and script views**
  Depends: F1, E1 | Read: docs/analysis/02
  - [ ] template management and script editor as found in the analysis

- [ ] **F6 Remaining windows**
  Depends: F2-F5 | Read: docs/analysis/02
  - [ ] split into one step per window group in this file, then do them one at a time

## Phase G: Packaging and wrap-up

- [ ] **G1 Windows build** Depends: B4, F1 | Read: spec/13-packaging.md
  - [ ] jlink and jpackage config, .exe with embedded runtime, module checks documented
- [ ] **G2 Linux build** Depends: G1 | Read: spec/13-packaging.md, spec/08-taskbar.md
  - [ ] .desktop file matching the taskbar adapter, installable package if feasible
- [ ] **G3 macOS build** Depends: G1 | Read: spec/13-packaging.md
  - [ ] .app with embedded runtime
- [ ] **G4 Run scripts** Depends: B2 | Read: spec/13-packaging.md
  - [ ] run.bat and run.sh with Java check, forwarding all arguments
- [ ] **G5 Packaged-build verification and CI packaging**
  Depends: G1-G4, E8 | Read: spec/13-packaging.md
  - [ ] CI matrix builds per OS, verification checklist for packaged builds
- [ ] **H1 Documentation wrap-up** Depends: all | Read: spec/12 (contributor guide), spec/09 (rule 13)
  - [ ] README, how to add a language, how to add web, API or CLI adapters later