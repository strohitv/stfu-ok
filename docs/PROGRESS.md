# Progress
Last session: 2026-12-13, step F1b app start done (DEC K2, L1-L4), tagged step-F1b.
Next: F2 upload queue view and custom component (test list gate).
F1b: CoreExecutorScheduler (stfu-adapter-system): daemon timer thread
"stfu-scheduler" hands due tasks to the core executor; cancel while
waiting there wins; close drops/ignores; rejected hand-over logged once.
SchedulerContract (testkit) for fake and adapter; PathRules.forOsName.
Wiring: coreExecutorScheduler, systemPathRules; fakes now @Primary.
ProductionStartupIT starts the context without fakes.
Manual (Linux KDE Wayland): JAR starts in ~3.5 s, window opens, closing
ends the JVM with 0. OPEN: one BufferOverflowException from
JFXPanel.paintComponent at first paint each start (app keeps running).
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
mvn clean verify: 1330 tests green.
