# Progress
Last session: 2026-12-09, step C6a done (tag step-C6a), merged into main.
C6 split (DEC Q31i): C6a modes (done), C6b safety rescan (next, test list
already accepted: items 8-18 of the C6 list, see DEC Q31).
DirectoryChangeSource port (Active/Failed, listener: changed, overflow,
unavailable) + FakeDirectoryChangeSource (refuse, send, signals, counts).
AutoUploaderSettings.pollingInterval 10 s (min 2 s). DirectoryMode per
directory: NATIVE / POLLING (same scan routine) / UNAVAILABLE (probe, then
native retry + scan, else polling); waiting files of a gone directory drop.
Mode changes logged (INFO) and announced (DIRECTORY_MODE_CHANGED);
AutoUploaderPort.directoryModes (READ). stop() ends all of it.
Overflow signal is not handled yet (C6b). AutoUploaderService is 230 lines:
consider extracting directory monitoring during C6b (refactor).
Open questions: none. Next by plan order: C6b.
Last run: mvn clean verify green: 203 unit tests (184 testkit, 19 app), 9 ITs.
