# PS7c Control program: test list (DEC Q298, Q302, Q303, Q306, X8, Q312-Q320; owner: accepted)

"STFU-OK Playlistservice", the small desktop program of Q302: the PS7a window without stfu-ok, a service on this
computer (state, start, stop, log folder) or another one (Q314 c), tray and background (X8), notices of failed
tasks (Q303) and start with the login. One step (Q312 b). Not here: setting the service up as an OS service and
its question (PS9, as PS7b P10), packaging (PS10, G). New program: no characterization tests.
Answers: Q312 (b) one step; Q314 (c) this computer by default plus "anderer Dienst"; Q313, Q315-Q320 (a).
Items 41-44 were added for Q314 (c); item 17 of the draft was dropped (the tray is in this step).

## Tests

### Shared desktop modules (Q313 a; refactorings with their tests moved)
- [x] R1 InstanceLock, InstanceChannel and the "show" request move to a shared module; stfu-ok's tests stay green.
- [x] R2 Desktop notifications (tray, D-Bus, choice) move to a shared module; same. (Opening a folder stays in
      stfu-ok: ten lines, the control program has its own opener, item 14.)
- [x] R3 ApplicationDataDirectory moves from stfu-jdbc-support into a small module stfu-os-folders, so the control
      program finds the service's default folder without JDBC (added during the step).
- [x] R4 The choice of the OS secure storage (Secret Service, Credential Manager, Keychain) moves from the
      service's OsTokenStore into stfu-os-secrets (OsPasswordEntries), for the key of another service (added).
- [ ] B1 Module stfu-ok-playlistservice-control (package playlistservice.control, Spring Boot non-web, JavaFX in a
      Swing host); architecture rule: no stfu-ok package, no service internals, only the client and the window.

### Program and one instance
- [x] 1 The program starts with its own folder; a missing folder is created.
- [x] 2 A second start sends "show" to the running one and ends with exit code 0.
- [x] 3 "show" brings the window back.
- [x] 4 Its texts are German or English (Q320 a): stored choice, else the system language.

### Finding the local service (Q314 a)
- [x] 5 The default instance folder of the service is used, or the one in control.properties.
- [x] 6 Port and listening from playlistservice.properties, defaults without the file (45892, this computer).
      (The listening setting does not change the address on this computer: always localhost.)
- [x] 7 The address is https://localhost:<port>; the key comes from access-key; the fingerprint from tls/.
- [x] 8 A given certificate (tls.certificate) is trusted by the system or by its own fingerprint.
- [x] 9 No instance folder: the window says "Kein Playlistservice auf diesem Computer eingerichtet".
- [x] 10 An unreadable access-key file: its text, no crash, the key is never logged.

### Another service (Q314 c)
- [ ] 41 Settings "Dienst": "auf diesem Computer" (default) or "anderer Dienst" with address, access key and
       remembered certificate ("Vergessen"), "Verbindung testen" with the trust question as in stfu-ok (PS7b P5).
- [x] 42 The key of another service is kept in the OS credential store (stfu-os-secrets), never in the file or log.
- [x] 43 For another service the window connects with those values; a renewed key is stored.
- [x] 44 For another service start, stop, the log folder and the lock-based state are not offered.

### State and window
- [x] 11 State "läuft" (version), "läuft nicht" (lock free), "läuft, aber nicht erreichbar" (lock held, no answer).
- [x] 12 The state is checked again every 10 s while the window is shown.
- [ ] 13 The PS7a window shows the local service when it runs; a renewed key needs no storing (the service writes
       access-key) and the window reconnects with the new one.
- [x] 14 "Logverzeichnis öffnen" opens the service's logs folder; a missing folder says so.
- [x] 15 "Einstellungen" (the program's own): instance folder, language; saved in control.properties.
- [ ] 16 A language change switches the program's texts and the PS7a window.

### Start and stop (Q315 a, Q316 a)
- [x] 18 Service API: POST /api/v1/stop with the key answers 202 and ends the service gracefully; without the key
       401 (contract on the fake and the real service).
- [x] 19 Client port stop(); the fake records it and stops answering.
- [x] 20 "Starten" runs java -jar <service JAR> with the instance folder as a separate process; only while it is
       not running.
- [ ] 21 The JAR is found next to the program's JAR, else from the setting; none found: its text.
- [ ] 22 "Stoppen" asks first, then calls stop; the state turns to "läuft nicht".

### Tray and background (X8, Q271 a)
- [ ] 23 With a visible tray the icon is shown; closing the window keeps the program in the tray.
- [ ] 24 The tray menu: "Fenster öffnen", "Starten"/"Stoppen", "Logverzeichnis öffnen", "Beenden".
- [ ] 25 Without a tray (or "Kein Tray-Symbol sichtbar") closing asks: in the background or quit.
- [ ] 26 The first close says once that the program goes on in the background.

### Failed-task notifications (Q318 a)
- [ ] 27 Every 60 s the tasks failed since the last check are read; one notification per new failure.
- [ ] 28 More than 5 at once: 5 and "und N weitere".
- [ ] 29 The last check time is stored; a restart does not repeat old failures.
- [ ] 30 A service that is down or refuses: no notification, the next check tries again, one log line.
- [ ] 31 Notifications off (setting): no checks.
- [ ] 32 The notification texts in German and English.

### Start with the login (Q319 a)
- [ ] 33 Linux: switching on writes ~/.config/autostart/stfu-ok-playlistservice-control.desktop, off removes it.
- [ ] 34 macOS: a LaunchAgent plist with RunAtLoad; Windows: a shortcut in the Startup folder (command files
       tested by their content, the OS calls behind a port).
- [ ] 35 The command is the running Java with the program's JAR; started this way the window stays hidden.
- [ ] 36 The setting shows the real state (the file exists) on open.

### Architecture, texts, docs
- [ ] 37 Rule for the control program (fixtures); the shared modules have no stfu-ok or service types.
- [ ] 38 i18n checks cover the new bundle; FXML lists updated.
- [ ] 39 Smoke: the program starts on a temporary folder with a running test service and shows "läuft".
- [ ] 40 README: the program, its folder, start and stop, tray, notifications, autostart; manual checklist per OS
       (tray, notification, autostart).
