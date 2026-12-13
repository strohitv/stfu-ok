# Progress
Last session: 2026-12-13, step F2 upload queue view blocked [!] (Q139-Q144).
Next: F2 once DECISIONS.md has the answers (thumbnails, actions, order, steps).
F1b: CoreExecutorScheduler (stfu-adapter-system): daemon timer thread
"stfu-scheduler" hands due tasks to the core executor; cancel while
waiting there wins; close drops/ignores; rejected hand-over logged once.
SchedulerContract (testkit) for fake and adapter; PathRules.forOsName.
Wiring: coreExecutorScheduler, systemPathRules; fakes now @Primary.
ProductionStartupIT starts the context without fakes.
Fixed after F1b: window opened 0x0 (apply scoping), and JavaFX drew at
1.25 vs Swing 1.0 on Linux (BufferOverflowException); FxScale sets
glass.gtk.uiScale to Swing's scale. Manual run: 1024x720, no exception.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
mvn clean verify: 1330 tests green.
