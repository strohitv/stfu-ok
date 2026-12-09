# Progress
Last session: 2026-12-10, step E1 Kotlin script runtime blocked [!], after
D3 (done, tagged step-D3).
Waiting for answers to Q83-Q87 in docs/QUESTIONS.md:
- Q83 session engine: K2 REPL (experimental impl API) or stable host API.
- Q84 timeout value, property, and the session after a timeout.
- Q85 built-in function names (old PascalCase or Kotlin style), imports.
- Q86 FindNumber: port the culture quirks exactly or fix them (SC10).
- Q87 base folder for relative extra JAR paths.
Spike (scratchpad, not committed): K2 REPL in Kotlin 2.5.0 shares state,
survives errors, constants via a host object, compiled snippets reusable.
After the answers: record them in DECISIONS.md, set E1 back to [ ], then
show the test list (Gate) on branch step/e1-script-runtime (question
commit merged). Last run (D3): mvn clean verify green; no build this time.
