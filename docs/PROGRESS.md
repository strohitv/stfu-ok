# Progress
Last session: 2026-12-08, step B2 done (tag step-B2), merged into main.
Walking skeleton: WatchPathPort (add, list per account) implemented by
WatchPathService over the WatchPathRepository port; in-memory fake and an
abstract repository contract in stfu-testkit (contract proven able to fail
by a temporary mutation). Old-app defaults for a new directory live in
WatchPath.newWithDefaults. Run mode: Launcher behind main forwards all
arguments, RunModeResolver gives DESKTOP, RunMode bean in the context.
Tests: use-case and acceptance tests are in stfu-testkit/src/test (core
cannot depend on testkit). Last run: mvn clean verify green: 12 unit tests
(9 testkit, 3 app) and 2 integration tests.
Deferred as agreed: duplicate-directory rejection (C4/C5), versions and
error codes (C2), default template (C4). README updated.
Next step: B3 (architecture tests, Gate: test list).
