# Progress
Last session: 2026-12-10, step E1 Kotlin script runtime done, merged,
tagged step-E1. Next open step: E2 Credential store.
E1 built (DEC Q83-Q87): stfu-script-api (built-ins in both spellings,
FindNumber fixed per Q86, ScriptEnvironment for constants) and
stfu-adapter-script (KotlinScriptPort on the experimental K2 REPL,
one session per video, timeout per run with spoiled session, compile
cache by JARs plus code chain, extra JARs, hidden app classes); wired
in stfu-app (ScriptConfiguration, stfu.scripts.timeout 10s); README
documents the sandbox limits. Deviation from the test list: ReadFile on
a directory gives "" as the old File.Exists did (it was "throws").
Open: global extra-JAR list not stored yet (F views); packaging check G5.
Last run: mvn clean verify green: 496 + 81 + 5 + 7 + 32 + 23 unit tests,
63 + 24 ITs, none skipped.
