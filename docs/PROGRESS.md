# Progress
Last session: 2026-12-13, step E12b done (owner request, DEC Q114-Q121, I1-I8), tagged step-E12b.
Next: E13 Updater adapters is blocked on Q122-Q130 (docs/QUESTIONS.md); after the answers, its test list.
E12b: EndAction RUN_COMMAND / RUN_SCRIPT; EndActionPort.run(EndCommand,
closeApp). Stored EndActionSettings (keys endAction.*, in the export);
the end action itself is chosen per run. RunControlService checks at
start (END_COMMAND_MISSING, END_SCRIPT_MISSING), runs at the end.
EndCommandRunner (stfu-adapter-system): home folder, shell or script by
OS, logs exit code + last 20 lines; close-app: output to
logs/end-action-<UTC>.log, then ApplicationExit. Command text never logged.
German texts for the new error codes and the settings UI come in F.
CI runs EndCommandRunnerIT on Windows and macOS (not seen yet).
E12 (end actions, process watcher) also done today; Seen on Linux only.
mvn clean verify green: 19 test runs, 1230 tests, 0 failures, 0 skipped.
