# Progress
Last session: 2026-12-17, step F3c done (tag step-F3c; test list accepted, DEC S1-S4).
Next: F4 paths (AutoUploader) management view (no test-list gate).
F3c: speed-limit.fxml included in queue.fxml under the list; SpeedLimitController
(prototype bean, checked @Primary BandwidthLimitPort) + SpeedLimitModel (read once at
start, every change set at once on the core executor, refusal shows the error and re-reads).
SpeedUnit/ShownLimit: decimal units, number 1..99999, largest whole unit else kByte/s up.
No core change. Test factories that load main/queue views must map SpeedLimitController.
German texts to review: queue.speedLimit and queue.speedLimit.unit.* (old app's texts).
Flaky locally: SwingHostIT.theInitialSizeIsLimitedToTheUsableScreenArea failed 2 of ~12
full verifies on KDE/Wayland (790x598 instead of 800x600); passes alone. Not touched.
Not done: no manual run of the window. Always run full mvn -o verify before code commits.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
