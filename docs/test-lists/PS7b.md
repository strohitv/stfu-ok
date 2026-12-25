# PS7b stfu-ok integration: test list (DEC Q272, Q289, Q306, Q277; owner: accepted)

stfu-ok shows the PS7a window (Q272) and keeps the connection to the service: a group "Playlistservice" in the
settings dialog with on/off, address, access key (credential store), remembered certificate with "Vergessen" and
"Verbindung testen", and a "nicht eingerichtet" state with a button to the settings (Q289). Not here: the upload
step and the template settings (PS8), the control program (PS7c), setting the service up (PS9). The old app had a
host/port/user form without TLS: no characterization tests, the new parts are deliberate differences (Q277, Q278).

## Proposals in this list (accepting the list accepts them)
- P1 Default address. Q289 says "localhost:10800", the port of the old service; PS5 P4 (accepted) gave the new
  service the port 45892. (a) The field starts with "localhost", which the client turns into
  https://localhost:45892 (PS6); (b) "localhost:10800" as written in Q289. Recommendation: (a), (b) never reaches
  the new service.
- P2 Stored settings. PlaylistServiceSettings (placeholder since C15, never editable) becomes
  {enabled, address, trustedFingerprint}; host, port and user go. Stored in app_setting as
  playlistService.enabled/.address/.trustedFingerprint (installation-wide, like today; Q52, Q77). The access key
  lives in the credential store as the global secret "playlist-service-access-key" (Q278, Q291) and never in the
  database, the export or a log. Old rows playlistService.host/.port/.user: (a) a Flyway migration V13 (SQLite and
  PostgreSQL; V10-V12 exist already) deletes them; (b) they stay and are ignored. Recommendation: (a). The export (D3) writes enabled,
  address and trustedFingerprint instead of host, port and user (there is no import, so nothing reads the old
  form); the existing export test changes with it (requirement change, not a weakened test).
- P3 Core and modules. The core may not use the PS6 client (core rule), so:
  - inbound port PlaylistServiceConnectionPort (new use case PlaylistServiceConnectionService):
    connection(caller) → {enabled, address, trustedFingerprint, accessKeyStored} (READ);
    saveConnection(caller, edit) with accessKey null = keep the stored one (CHANGE_CONFIGURATION);
    test(caller, address, accessKey?, trustedFingerprint?) with the stored key when none is given
    (CHANGE_CONFIGURATION); storeRenewedKey(caller, key) (CHANGE_CONFIGURATION);
    clientSettings(caller) → NotSetUp or Ready(address, accessKey, trustedFingerprint) for the window, the key
    hidden in toString (CHANGE_CONFIGURATION, so only callers that may change it get the key);
  - outbound port PlaylistServiceConnector in the core: isValidAddress(address) and test(...) → core types
    Connected(version, trust SYSTEM or FINGERPRINT), UnknownCertificate(fingerprint, subject),
    CertificateChanged(remembered, presented), Failed(kind, detail) with kind INVALID_ADDRESS, UNREACHABLE,
    ACCESS_DENIED, INCOMPATIBLE_VERSION, SERVICE_ERROR, UNEXPECTED_ANSWER;
  - new module stfu-adapter-playlistservice (package ink.stroh.stfuok.adapter.playlistservice) implements it with
    the PS6 client (PS8 adds the upload step's adapter there); a fake FakePlaylistServiceConnector in stfu-testkit;
    a contract test runs on both.
  (b) The settings dialog and the window use the PS6 client directly, without the core. Recommendation: (a): one
  place for the key, permissions checked, the core stays free of the client.
- P4 Validation on "Speichern": with "verwenden" on, a blank or invalid address (P3 isValidAddress, the PS6
  rules) is INVALID_SETTING for field playlistService.address, and no key (none stored, none given) is
  INVALID_SETTING for playlistService.accessKey; nothing is stored then. With "verwenden" off everything is
  stored as entered without a check. A failing credential store gives a new error code CREDENTIAL_STORE_FAILED
  ("Der Zugangsschlüssel konnte nicht im Schlüsselbund gespeichert werden: {0}").
- P5 Certificate in the dialog (Q277, Q289): the group shows "Zertifikat: keines" or the remembered fingerprint,
  with "Vergessen" (only with one). "Verbindung testen" tests the values in the dialog, not the saved ones:
  - system-trusted or remembered: "Verbunden, Version {0}" plus "vom System vertraut" or "gemerktes Zertifikat";
  - unknown: a question with fingerprint and subject, "Diesem Zertifikat vertrauen?"; "Ja" puts the fingerprint
    into the dialog and tests again, "Nein" shows "Zertifikat nicht vertraut";
  - changed: refused with a warning showing both fingerprints and the hint "Wenn das erwartet ist (neues Zertifikat
    des Dienstes): Vergessen, dann erneut testen"; never trusted from this warning;
  - other failures: their text (the same wording as the window's status line, from stfu-ok's own bundle).
  Changing the address clears the remembered fingerprint in the dialog. Everything is stored only with
  "Speichern"; "Abbrechen" keeps the stored values. Speichern saves the general settings first, then the
  connection; when the connection is refused, its text shows and the dialog stays open.
- P6 Access key field: a password field, empty on open, prompt text "gespeichert" when a key is stored, else
  "nicht gespeichert"; an empty field keeps the stored key, a typed one replaces it. Fields other than
  "Playlistservice verwenden" are disabled while it is off.
- P7 Window in stfu-ok: "Verwalten" > "Playlistservice..." (always enabled; KB2 regroups the menu later). One
  non-modal Stage; a second open brings it to the front. Not set up (off, or no address or key): a pane
  "Der Playlistservice ist nicht eingerichtet." with "Einstellungen öffnen". Set up: the PS7a window with a
  WindowContext from clientSettings: an HttpPlaylistServiceClient, the address, the UI locale, worker and JavaFX
  executors, a waiter thread, the clock's zone, the browser (Desktop.browse, answers false on failure), a Ticker
  on SchedulerPort (P8), onAccessKeyRenewed → storeRenewedKey, openSettings → stfu-ok's settings dialog. Closing
  the Stage calls window.close(). A language change (F16) switches the open window and its title. After
  "Speichern" in the settings an open window is built again with the new connection.
- P8 Ticker for stfu-ok: SchedulerTicker in stfu-adapter-ui on the existing SchedulerPort (schedules itself again
  after each run; closing cancels), tested with the manual scheduler fake.
- P9 A renewed key that cannot be stored (credential store fails): the service already has the new key, so it
  must not get lost. A warning "Der neue Zugangsschlüssel konnte nicht gespeichert werden" shows the key once in
  a read-only, selectable text field to copy; it is never logged. (b) only the error text. Recommendation: the
  warning with the key.
- P10 The setup question in stfu-ok's window (Q306, "Benutzerdienst", "Systemdienst", "Nein", "Nicht mehr fragen"
  since Q304). To ask it, stfu-ok must know that the service runs on this computer and is not set up as a
  service; the API does not tell that yet, and the setup itself is PS9 (whose PLAN item already lists "in
  stfu-ok's window"). (a) The question moves to PS9 completely; PS7b's PLAN item is changed to say so;
  (b) PS7b already shows it with a new API field, but every answer except "Nein" and "Nicht mehr fragen" does
  nothing until PS9. Recommendation: (a).
- P11 Architecture: inside stfu-ok, the PS6 client and the window module are used only by
  adapter.playlistservice, adapter.ui.playlistservice and the wiring (new rule with fixtures); the core rule
  already keeps them out of the core. New texts (German, English) in i18n/messages, reviewed by you in the diff.

## Tests

### Core: PlaylistServiceConnectionService (stfu-core, fakes)
- [x] 1 connection() without saved data: off, address "localhost", no fingerprint, no key stored.
- [x] 2 saveConnection stores enabled, address and fingerprint and the key under "playlist-service-access-key";
      connection() then says accessKeyStored and never contains the key.
- [x] 3 saveConnection with accessKey null keeps the stored key; with a new one replaces it.
- [x] 4 On with a blank address → INVALID_SETTING playlistService.address, nothing stored.
- [x] 5 On with an address the connector calls invalid → INVALID_SETTING playlistService.address.
- [x] 6 On without a stored or given key → INVALID_SETTING playlistService.accessKey.
- [x] 7 Off: any address and no key are stored without a check.
- [x] 8 A failing credential store → CREDENTIAL_STORE_FAILED; the settings are not stored either.
- [x] 9 test() passes address, given key and fingerprint to the connector and returns its answer.
- [ ] 10 test() without a key uses the stored one; with none at all → INVALID_SETTING playlistService.accessKey.
- [ ] 11 storeRenewedKey replaces the stored key; a failing store → CREDENTIAL_STORE_FAILED.
- [ ] 12 clientSettings: NotSetUp when off, when the address is blank or when no key is stored; else Ready with
      the stored values; Ready.toString contains no key.
- [ ] 13 A caller with READ only is refused for saveConnection, test, storeRenewedKey and clientSettings.

### Connector contract (stfu-testkit contract; fake and adapter)
- [ ] 14 Contract: a valid address passes isValidAddress, "http://x", "x:0" and "" do not.
- [ ] 15 Contract: test() against a reachable service with the right key → Connected with the version.
- [ ] 16 Contract: a wrong key → Failed ACCESS_DENIED.

### Adapter stfu-adapter-playlistservice (FakePlaylistServiceClient from the PS6 testkit)
- [ ] 17 Every ClientError maps to its core result: UnknownCertificate and CertificateChanged with their
      fingerprints and subject, InvalidAddress, Unreachable, AccessDenied, IncompatibleVersion, ServiceError
      (detail = code), UnexpectedAnswer.
- [ ] 18 Connected with ServiceTrust System or Fingerprint → trust SYSTEM or FINGERPRINT.
- [ ] 19 The client is built with address, key and the given fingerprint (PlaylistServiceConnection), a new one
      for every test.

### Persistence and export
- [x] 20 Repository contract (SQLite, PostgreSQL): the new fields round-trip; defaults until saved; a blank
      fingerprint reads as none.
- [x] 21 Migration V13 removes playlistService.host/.port/.user and leaves other settings (both vendors).
- [x] 22 The export writes enabled, address and trustedFingerprint, no key, no host/port/user.

### Settings dialog (stfu-adapter-ui, model tests with QueueExecutor-like executors)
- [ ] 23 Open fills the group: checkbox, address, empty key field with prompt "gespeichert"/"nicht gespeichert",
      "Zertifikat: keines" or the fingerprint.
- [ ] 24 The fields are disabled while "verwenden" is off; "Vergessen" only with a fingerprint.
- [ ] 25 "Vergessen" clears the fingerprint in the dialog only; Abbrechen stores nothing.
- [ ] 26 Changing the address clears the remembered fingerprint in the dialog.
- [ ] 27 "Verbindung testen" shows "Teste ..." and then "Verbunden, Version 1.2.3, vom System vertraut" or
      "..., gemerktes Zertifikat".
- [ ] 28 Unknown certificate asks with fingerprint and subject; "Ja" takes the fingerprint and tests again,
      "Nein" shows "Zertifikat nicht vertraut".
- [ ] 29 Changed certificate shows the warning with both fingerprints and the hint; the fingerprint stays.
- [ ] 30 Every other failure shows its text.
- [ ] 31 Speichern saves the general settings, then the connection (key only when typed); success closes.
- [ ] 32 A refused connection shows the field's label in the text and keeps the dialog open.
- [ ] 33 After a successful save the "connection changed" callback runs once.

### Window in stfu-ok (stfu-adapter-ui, headless JavaFX)
- [ ] 34 SchedulerTicker runs the action every period on the manual scheduler; close stops it.
- [ ] 35 The browser function answers true on success and false when browsing fails.
- [ ] 36 Not set up: the pane with its text; "Einstellungen öffnen" calls the settings opener.
- [ ] 37 Set up: the PS7a window is shown with the address and connects (FakePlaylistServiceClient).
- [ ] 38 Opening twice keeps one Stage and brings it to the front.
- [ ] 39 Closing the Stage closes the window (its ticker stops).
- [ ] 40 A renewed key goes to storeRenewedKey; when that fails, the warning shows the key in a read-only field.
- [ ] 41 A language change switches the open window, the not-set-up pane and the Stage title.
- [ ] 42 "Connection changed" builds an open window again with the new settings; a closed one stays closed.
- [ ] 43 The menu entry "Verwalten" > "Playlistservice..." is enabled without a channel and opens the window.

### Architecture, texts, wiring
- [ ] 44 Rule: the PS6 client and the window module only in adapter.playlistservice, adapter.ui.playlistservice
      and the wiring; a fixture breaks it.
- [ ] 45 i18n checks cover the new texts in German and English (existing checks, new keys only).
- [ ] 46 Smoke: the started app opens "Playlistservice..." and shows the not-set-up pane.

### Docs
- [ ] 47 README: the settings group, the window in stfu-ok, the new module; PLAN PS7b item without Q306 (P10 a).
