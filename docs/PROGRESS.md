# Progress
Last session: 2026-12-17, F4 answers recorded (DEC Q154-Q163: one step, test-list gate);
F4 blocked again on Q164 (empty default template for paths) and Q165 (export); then test list.
F4 findings: WatchPathPort has only add and list; no update, remove, order, last detected
file, or template query for the UI; AutoUploaderPort has markAllAsUploaded and
directoryModes (event DIRECTORY_MODE_CHANGED). The run reads directories at its start.
Last detected file: AutoUploaderService.enqueue is the one place to record it. No F4 branch yet.
Fix branch fix/main-window-size-race (merged): flaky SwingHostIT size check was Java's
X11 frame border race (DEC R2); exact size now in InitialSizeTest, IT checks it fits.
German texts to review: queue.speedLimit and queue.speedLimit.unit.* (F3c).
Not done: no manual run of the window. Always run full mvn -o verify before code commits.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
