# Project rules (loaded at the start of every session)

## What this is
A Kotlin rewrite of a C#/.NET YouTube video uploader (template engine with
user scripts, AutoUploader with directory monitoring). The old C# source is
in legacy-csharp/ as a read-only reference.

## Session protocol
- One step of docs/PLAN.md per session. Never start a second step except if
  clearly asked.
- Read only the files listed under "Read" in the current step. Never read
  other docs/spec files, and never read docs/archive/.
- docs/spec says WHAT to build. This file and docs/PLAN.md say HOW and WHEN.
  If they conflict, this file and the plan win. References inside the spec to
  "How to work" or "Step-by-step delivery" are replaced by this file.
- Never decide open questions yourself. Add them to docs/QUESTIONS.md, mark
  the step [!], and stop. Answers are in docs/DECISIONS.md and override the
  spec.
- At the start: read docs/PROGRESS.md and docs/DECISIONS.md, run git status.
- At the end: overwrite docs/PROGRESS.md (max 15 lines), commit, stop.
- A step that is too big may be split in docs/PLAN.md. Never add features
  that are not in the spec or docs/V1-ADDENDUM.md.
- If the legacy source contradicts or goes beyond the spec (a feature the
  spec does not mention, or different behavior), do not silently follow
  either. Write it to docs/SPEC-CHANGES.md with the source location and a
  proposal, and stop that step with [!] if it affects it. The owner decides.
- docs/V1-ADDENDUM.md describes version 1 features beyond the spec. Read only
  the section named in the step. docs/DECISIONS.md overrides the spec.

## Legacy source (legacy-csharp/, legacy-playlistservice/)
- legacy-csharp/ is the old C# app, legacy-playlistservice/ the old Java
  playlist service (phase PS). Every rule of this section applies to both
  (all legacy-* folders are git-ignored).
- Read-only. Never modify, build, run or commit it (it is git-ignored), and
  never copy code from it. Port behavior, not code.
- Use it to document behavior in docs/analysis/ and to write
  characterization tests. Do not invent details. If the source does not say,
  ask.
- docs/analysis/00-legacy-findings.md is a first reading of the source. Use
  it as a starting point, verify every item in the code, correct it, extend
  it. Credentials were removed from the C# source. legacy-playlistservice/
  still holds a Google API key (utils/ServiceUpdater.java:28, also in its
  built JARs); search for secrets before printing a file and redact them.
  Never print or copy secrets (report file:line only), and never log
  tokens, passwords or client secrets.
- docs/analysis/15-playlistservice-old.md is the reading of
  legacy-playlistservice/.
- C# source files are UTF-8 with BOM and CRLF, the Java files of
  legacy-playlistservice/ CRLF. Strip \r when grepping.
- Naming: call the update feature "Updater" or "Automatic Update", never "auto-updater" (confusable with the AutoUploader).

## Fixed technical decisions
- Kotlin (latest stable) and JDK 25 (LTS). Spring Boot in non-web mode.
- Hexagonal architecture. The core depends on no framework (no Spring, UI,
  JDBC, YouTube library, file watching, credential or console libraries).
  Ports use plain types only.
- UI: JavaFX windows (Stages) only, no Swing (DEC Q353 b, owner
  2026-12-27). All views in FXML,
  controllers created through Spring. Reusable parts are fx:root custom
  components, not Control + Skin. Text only from ResourceBundles (German
  now, other languages later).
- Maven from the installed binary. No Maven wrapper.
- Database: SQLite default, PostgreSQL optional, Flyway migrations with one
  folder per vendor. Account-scoped data.
- Scripts: Kotlin scripting host API with a custom script definition. No
  JSR-223.
- Legacy C# Support (DEC X12): on Windows, a template may run its scripts
  as C# through separate .NET host processes with the Roslyn DLLs of the
  user's own old stfu installation; stfu-ok ships neither; the core sees
  only the ScriptPort.
- YouTube: Google's official API client library, only inside the YouTube
  adapter. Resumable uploads with resume are required in version 1.
- Web frontend, remote API and CLI come later. Only prepare for them.

## Working method (TDD)
- RED: one failing test, confirm it fails for the right reason. GREEN: the
  simplest code that passes. REFACTOR with all tests green. Repeat in small
  steps. Never more than one failing test at a time.
- No production code without a failing test. Exceptions: build and
  configuration without logic, FXML layout, resource bundle entries,
  generated code, labeled throw-away spikes that are never committed.
- Never weaken, skip, delete or disable a test to get green. Bugs get a
  failing test first.
- Hand-written fakes over mocking frameworks. Contract tests for every port
  with several implementations. Fast, deterministic tests: injected clock
  and schedulers, no Thread.sleep, no real I/O in core tests.
- Ported behavior gets characterization tests derived from legacy-csharp/.
  Flag every deliberate difference.

## Git
- Work on a branch per step: step/<id>-<short-name>, created from main.
- Commit after every green step or refactoring. A commit is ONE red-green
  cycle, OR one refactoring, OR one build/CI/docs change. Never mix them.
- Every commit builds and passes all tests. Never commit a failing or
  disabled test. Tick the PLAN.md item in the commit that completes it.
- Commit message: <type>: <emoji> <title>, in English, nothing else, exactly
  like the existing history (for example "docs: 📝 further refine project
  plan"). Types and emoji: feat ✨, fix 🐛, test ✅, refactor ♻️, build 📦,
  ci 👷, docs 📝, chore 🔧 (chore 🙈 for .gitignore changes). No scope.
  Title in imperative mood, lowercase start, no trailing period, first line
  at most 72 characters. A short body after a blank line only when
  necessary. No footers, trailers or links.
- Before each commit check git status and git diff --staged. No secrets,
  database files, logs, build artifacts or legacy-csharp/.
- At the end of a step (and of a fix/ or other branch) push the branch
  (git push -u origin <branch>) and wait for its CI run (gh run watch in
  the background). On a failure read the failing job's log and fix it on
  the branch following the TDD rules (the red CI run counts as the failing
  test), then push again. An external glitch (for example a download
  error from Maven Central) gets one rerun (gh run rerun --failed)
  instead of a code change. After three failed fix attempts, or when a
  fix needs a decision of mine (secrets, a new dependency, other
  behavior), stop and ask.
- Exception: a branch that changes only Markdown files is NOT run in CI
  and NOT waited for. Push it and merge it right away (owner 2026-12-21).
- Exception: when the macOS job gets no runner (cancelled, no step ran),
  every other job of the run is green and the branch changes nothing
  macOS-specific, the run counts as green, without a rerun (owner
  2026-12-27).
- Only when every job of the branch's latest run is green: merge into
  main WITHOUT squashing, then tag it step-<id> (steps only). Do not push
  main or tags. Never add remotes, never rewrite pushed or merged history
  (no amend, rebase or force push). No git reset --hard on work I have
  seen.

## Done when (every step)
- All tests of the step pass (unit, plus integration where relevant), the
  architecture tests pass, no test is disabled, README updated, PLAN.md
  ticked, the pushed branch's CI run is green on every job (not for
  Markdown-only branches), branch merged
  and tagged.

## Gates
- "Gate: test list": write the detailed test list to docs/test-lists/<id>.md
  and show the WHOLE list in the chat (every proposal and item, as written;
  never only a link or a summary), then wait for my OK.
- "Gate: stop": finish the step and stop. I must act before the next step.

## Honesty and economy
- Report only test results you actually saw. If you cannot run a command,
  say so and tell me which command to run and what to expect.
- Keep output short. Do not paste whole files or long logs (exception:
  the test list of a "Gate: test list", see Gates). Read targeted
  parts of files. Final report: at most 25 lines.
- Before the first Maven command of a session, check that "mvn -v" reports
  Java 25. If not, stop and tell me.