# Progress
Last session: 2026-12-17, step F4 blocked (Q154-Q163 in QUESTIONS.md); F3c done before.
Next: owner answers Q154-Q163; then record them in DECISIONS.md and start F4 (or F4a).
F4 findings: WatchPathPort has only add and list; no update, remove, order, last detected
file, or template query for the UI; AutoUploaderPort has markAllAsUploaded and
directoryModes (event DIRECTORY_MODE_CHANGED). The run reads directories at its start.
No step branch exists for F4 (the empty one was deleted).
Fix branch fix/main-window-size-race (merged): flaky SwingHostIT size check was Java's
X11 frame border race (DEC R2); exact size now in InitialSizeTest, IT checks it fits.
German texts to review: queue.speedLimit and queue.speedLimit.unit.* (F3c).
Not done: no manual run of the window. Always run full mvn -o verify before code commits.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
