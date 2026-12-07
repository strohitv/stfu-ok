## Development method: step-by-step TDD
The whole application is built test-first, in small steps. This applies to
all code except where this section names an exception.

The cycle, for every single behavior:
1. RED: write ONE small failing test that describes the next behavior. Run it
   and confirm that it fails for the expected reason (an assertion about the
   missing behavior, not a compile error or a typo).
2. GREEN: write the simplest production code that makes the test pass, and
   nothing more than the test demands. Run the tests of the module and
   confirm that they all pass.
3. REFACTOR: with all tests green, clean up production code and test code
   (names, duplication, structure, architecture rules). Run all tests again.
   Never refactor while a test is red, and never mix refactoring with new
   behavior.
Then repeat. A cycle should take minutes. If a step feels big, split it into
smaller tests.

Rules:
- No production code without a failing test that demands it. Exceptions:
  build configuration, wiring and configuration without logic, FXML layout
  and resource bundle entries (these are covered by the automated checks in
  the i18n section and the FXML load tests), generated code, and throw-away
  spikes (see below).
- Never write tests in bulk after the code, and never have more than one
  failing test at a time. A written test LIST (plain behaviors, not code) can
  be prepared upfront.
- Never weaken, delete, skip or disable a test to reach green. Change a test
  only if the test itself was wrong or the requirement changed, and say so
  explicitly.
- Fix every bug test-first: write a failing test that reproduces it, then fix
  it.
- Double loop for each vertical slice: start with one failing acceptance test
  at the level of the inbound ports (with fake outbound adapters) that
  describes the main behavior of the slice. Then drive the implementation
  through smaller unit tests until the acceptance test passes.
- Walking skeleton: the first slice is the project and build skeleton with
  one trivial behavior driven through an inbound port, the architecture
  tests active from day one (each rule introduced with a red test first),
  the unit tests running in CI on all three operating systems, and the
  packaging pipeline stubbed. Everything later builds on it.

Test design:
- Fast, deterministic and independent. Core and application tests run in
  milliseconds with no real I/O, no network and no sleeping. Time comes from
  an injectable clock, background work from controllable executors or
  schedulers, randomness is injected. Never use Thread.sleep to wait for
  something. A flaky test is a bug that gets fixed immediately, not retried.
- Test doubles: prefer hand-written fakes of the ports (in-memory
  repositories, fake upload port, fake DirectoryChangeSource, fake clock,
  fake TaskbarProgress, fake credential store) over mocking frameworks. Use a
  mocking framework only where a fake is impractical, and justify it.
- Contract tests: every port with more than one implementation (for example
  fake and real) has an abstract contract test suite that all implementations
  must pass, including the fakes. This keeps the fakes honest.
- Behavior over implementation: test through public interfaces. One behavior
  per test, Arrange-Act-Assert, and names that describe the behavior (for
  example "restartsUploadFromBeginningWhenFileChangedSinceInterruption"). The
  tests are the readable specification.
- Characterization of the old app: where the C# source defines behavior
  (resume, template selection, file readiness, which information scripts
  receive), first write tests that capture that behavior, with examples
  derived from the source, and mark them as ported behavior. Flag every
  deliberate difference.
- Test pyramid: many unit tests, fewer integration tests (a real SQLite
  temporary file, PostgreSQL through Testcontainers, real temporary
  directories, a local stub HTTP server), very few end-to-end and packaging
  checks. Separate fast unit tests from slower integration tests in the
  Maven build (for example Surefire for unit tests and Failsafe or a profile
  for integration tests), so the unit suite runs in seconds. Document the
  commands.

Where TDD needs adaptation (do not skip the discipline, adapt the technique):
- Native and OS-specific code (directory watching adapters, taskbar adapters,
  the credential store, the OAuth loopback receiver, JFXPanel embedding,
  packaging): keep these adapters thin and put all decisions into
  core classes that are test-driven with fakes. Test the adapters test-first
  through the contract tests and integration tests wherever an automated test
  is possible. What cannot be automated goes onto a manual verification
  checklist in the README, and you say so explicitly.
- Spikes: if a real technical unknown has to be explored first (for example
  how the JDK WatchService behaves on macOS, how Kotlin scripting is hosted,
  how the Google library handles stored resumable sessions, JFXPanel with
  Spring), you may write a short throw-away spike. Label it clearly, keep it
  out of the main source tree, discard it afterwards, and implement the real
  thing test-first with what you learned. Report the outcome of each spike in
  the slice summary. Spikes are never committed to the main history (keep them
  in an uncommitted scratch directory, or on a separate branch that is not
  merged).
- UI: keep controllers thin. Presentation logic lives in view models and is
  test-driven without JavaFX where possible. Use TestFX for key interactions
  and a load test for every FXML view.
- Scripting: drive the script runtime port test-first (script definition,
  helper functions, timeouts, compile errors, caching, failing scripts).
- Persistence and migrations: test-first against SQLite and PostgreSQL, with
  the same tests on both.

Working agreement for every slice:
1. Write the test list for the slice first (behaviors, edge cases and error
   cases derived from the requirements in this prompt, including the resume
   cases where relevant) and show it to me before coding. Add items to the
   list as you discover them. Raise open questions at this point.
2. Work through the list with red-green-refactor, one test at a time.
3. A slice is done only when all unit, integration, architecture and i18n
   tests pass, no test is disabled, the README is updated, and the work is
   committed and merged as described in the Step-by-step delivery and git
   history section.
4. Report at the end of each slice: the final test list with status, the
   order in which you wrote the tests, the refactorings you did, the
   spikes (if any), the commands to run the unit and integration tests, and
   line and branch coverage of the core for information only. Do not write
   tests merely to raise a coverage number.
5. Honesty: report only test results that you actually ran. If you cannot
   execute commands in your environment, say so explicitly, still write the
   test before the production code in your output, and tell me which commands
   to run and which result to expect. Never claim that a test passed or
   failed without having seen it run.
6. Commit as you go, exactly as described in the Step-by-step delivery and git
   history section.

