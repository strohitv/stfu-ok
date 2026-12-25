# PS9 Service setup: test list (owner: accepted; DEC Q293, Q304, Q306, Q310, Q311, Q324-Q329)

Setting the service up as a user service or a system service on Linux (systemd), macOS and Windows, the question
where the user is, switching and removing. With Q324 (a): PS9a = items 1-24, PS9b = items 25-40. Not here: other init
systems and containers (guide, PS10).

## Proposals
- P1 Module stfu-ok-playlistservice-setup (package playlistservice.setup, Q325 a): no Spring, no UI; definitions are
  built as text, OS calls go through a CommandRunner seam (tests record them), the state is read from the files and
  the service managers' answers. Used by the service, the control program and stfu-ok (adapter.ui.playlistservice).
- P2 Every definition starts the running Java with the running JAR, `--stfu.playlistservice.folder=<folder>` and
  `--stfu.playlistservice.managed` (Q326, Q329), and restarts the service after a failure.
- P3 Names: unit stfu-ok-playlistservice.service, label ink.stroh.stfu-ok-playlistservice, task "STFU-OK
  Playlistservice".
- P4 The answer "Nicht mehr fragen" is setup-question=never in the service's settings (file or API); it holds for all
  three places (Q306).

## Tests
Definitions (PS9a: user service)
- [x] 1 Linux: the user unit (~/.config/systemd/user) with ExecStart as P2, Restart=on-failure, WantedBy=default.target.
- [x] 2 macOS: the LaunchAgent (~/Library/LaunchAgents) with ProgramArguments, RunAtLoad and KeepAlive.
- [x] 3 Windows: the task XML with a log-on trigger for the user, restart on failure, no time limit.
- [x] 4 Paths with blanks and quotes are written correctly in each format.
Setting up and the state
- [x] 5 Linux: writes the unit, then `systemctl --user daemon-reload` and `enable --now`.
- [x] 6 Linux: the lingering offer runs `loginctl enable-linger <user>` (through pkexec when needed).
- [x] 7 macOS: writes the plist, then `launchctl bootstrap gui/<uid> <plist>`.
- [x] 8 Windows: `schtasks /Create /TN ... /XML <file>` and starts the task.
- [x] 9 The state is "nicht eingerichtet", "Benutzerdienst" or "Systemdienst" from the files and the managers.
- [x] 10 A definition whose Java or JAR no longer exists is reported (Q329): "Einrichtung erneuern".
- [x] 11 A failing command gives its output as the text; nothing half-written stays (files written last are removed).
Start and stop through the manager
- [x] 12 A set-up service starts and stops with systemctl, launchctl or schtasks instead of the process and POST /stop.
- [x] 13 The control program uses them for "Starten" and "Stoppen" when a definition exists.
The question (Q306, Q326, Q328)
- [x] 14 The service asks at start only with a console, without the managed flag and environment, with
       setup-question=ask and without a definition.
- [x] 15 The terminal question offers "[b]enutzerdienst / [s]ystemdienst / [n]ein / nicht [m]ehr fragen" (German on
       a German system, else English); an unknown answer asks again. ("[s]ystemdienst" is added in PS9b.)
- [x] 16 "Benutzerdienst" sets it up and tells the user to end this start (the manager now runs the service).
- [x] 17 "Nein" goes on; "Nicht mehr fragen" writes setup-question=never into the settings file.
- [x] 18 With setup-question=never or a definition the service never asks.
- [x] 19 The control program asks when it shows the local service and the service is not set up and asks are allowed
       (API settings); "Nicht mehr fragen" goes through PUT /settings.
- [x] 20 stfu-ok's window asks the same when its address is this computer (localhost, 127.0.0.1, ::1).
- [x] 21 The question's texts in German and English in all three places.
Architecture and docs (PS9a)
- [x] 22 Rule: the setup module uses neither stfu-ok nor the service internals; stfu-ok uses it only in
       adapter.ui.playlistservice and the wiring; fixtures.
- [x] 23 README: user service per OS, the question, start/stop; manual checklist per OS.
- [x] 24 PLAN: PS9 split into PS9a and PS9b (Q324 a), PS9a ticked.
System service (PS9b, Q310 a, Q311 a, Q327)
- [x] 25 Linux: the system unit (/etc/systemd/system) with User=<user> and the same ExecStart.
- [x] 26 Linux: written and enabled through one pkexec call (`sh -c` with the unit on standard input); sudo in a
       terminal without a desktop.
- [x] 27 macOS: the LaunchDaemon (/Library/LaunchDaemons) with UserName, through osascript "with administrator
       privileges".
- [x] 28 Windows: the task XML with a boot trigger, logon type S4U as the user, restart on failure; created through
       an elevated PowerShell (UAC).
- [x] 29 A refused admin prompt changes nothing and says so.
- [x] 30 The service notes the token file is used where the OS store is unreachable without a login (Q311 a). Covered by the PS3 test
       ChoosingTokenStoreTest.withoutTheOsStoreTheFileIsUsedAndTheReasonIsLoggedAtInfo.
Switching and removing
- [x] 31 User → system service: the user definition is removed after the system one runs; and back.
- [x] 32 Removing a user service stops it and deletes its definition.
- [x] 33 Removing or changing a system service asks for admin rights again.
- [x] 34 The control program offers "Als Benutzerdienst einrichten", "Als Systemdienst einrichten", "Wechseln",
       "Entfernen" and "Einrichtung erneuern" by the state.
- [x] 35 The terminal and stfu-ok's "Systemdienst" answer use the same setup.
- [x] 36 Start/stop of a system service through the manager (admin where the system needs it).
Architecture and docs (PS9b)
- [x] 37 i18n checks; FXML lists.
- [x] 38 README: system service per OS, switching, removing; manual checklist per OS.
- [x] 39 The setup works against a fake runner in a full control-program context (smoke).
- [x] 40 PLAN: PS9b ticked.
