# Progress
Last session: 2026-12-08, step B3 done (tag step-B3), merged into main.
ArchUnit 1.5.1 (test scope, stfu-app). Rules in stfu-app/src/test/.../architecture:
ArchitectureRules (parameterized by root package), ArchitectureTest (production
classes of all modules), ArchitectureRulesTest (each rule proven against
violating and compliant fixtures; the YouTube rule uses a stand-in library
package because the real one is not on the class path yet).
Seven rules: core free of frameworks (allowlist), controllers, no UI types and
no console in ports/core, YouTube types only in packages named youtube, no
static account holder (heuristic), no secrets read by toString.
Conventions assumed: controllers end in "Controller"; YouTube adapter package
named "youtube". Not detected: secrets passed directly to a log call.
Last run: mvn clean verify green: 26 unit tests (9 testkit, 17 app), 2 ITs.
Next step: B4 (CI and test separation) or B5; C1/C2 now unblocked.
