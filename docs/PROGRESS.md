# Progress
Last session: 2026-12-11, step E5b done, merged, tagged step-E5b. Next: E6
Thumbnails, playlists, categories, languages.
E5b (DEC D1, D2): KotlinScriptPort waits through an internal RunTimer
(production: Future.get with the timeout; 1 s minimum now in the primary
constructor). Test TestTimer: no limit by default, records the timeouts
asked for, expireNextRunWhen { ... } ends a run once the script wrote a
"started" file. untimedPort() for every test that is not about timeouts.
30 s guards only around steps that take milliseconds when the code is
right. ScriptIT runs with stfu.scripts.timeout=PT5M.
Evidence: before the fix 5 of 5 loaded runs failed (ExtraJarsTest
theCompilerGetsTheCopiesOnly TimedOut); after, 10 of 10 passed with one
busy loop per core (load ~36). mvn clean verify green (unit
536+82+5+7+38+49+88+27, IT 63+7+29, none skipped).
