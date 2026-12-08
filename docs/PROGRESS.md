# Progress
Last session: 2026-12-09, step C6b done (tag step-C6b), merged into main.
Settings: safetyRescanInterval 10 min (min 1 min, null = off),
missesForPolling 3, missWindow 60 min (application properties, Q16).
Rescan: NATIVE only, staggered (i of n at interval*(1+i/n)), at once on
overflow and systemResumed(); back to native = scan + rescans again.
One timer per directory (poll, probe or rescan) via after(); one scan
guard per directory, requests during a scan = one follow-up scan.
Misses (rescan finds an unknown, not waiting file): WARNING log, counted
in MissTracker; enough misses in the window switch to POLLING.
stop() during a scan: runNumber makes the scan end without effect.
AutoUploaderService readiness tests run with rescans off (NO_RESCAN).
Mode/miss logs (INFO/WARNING) print to the test console.
Open questions: none. Next by plan order: see docs/PLAN.md.
Last run: mvn clean verify green: 219 unit tests (200 testkit, 19 app), 9 ITs.
