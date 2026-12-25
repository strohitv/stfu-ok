# PS7a Playlist service window: test list (DEC Q272, Q279, Q285-Q287, Q309, X9; owner: accepted)

The window of the playlist service as one fx:root component that stfu-ok (PS7b) and the control program (PS7c)
both show (Q272). It talks to the service only through the PS6 client port, so it works the same for a service on
this computer, in the LAN or on the internet (X9). Not here: the menu entry and the settings group in stfu-ok
(PS7b), the control program and its tray (PS7c), storing address, key and fingerprint (the host does that). The
old windows W15/W16 had no sign-in from the desktop and no playlist choice: no characterization tests, the new
parts are deliberate differences (Q279, Q287).

## Proposals in this list (accepting the list accepts them)
- P1 Module stfu-ok-playlistservice-window, package ink.stroh.stfuok.playlistservice.window: JavaFX controls and
  FXML, the PS6 client module, nothing of stfu-ok and no Spring. The host builds the component in code and hands
  it the client, the texts' locale, a worker executor, the JavaFX executor, the clock's zone and a "open this
  address in the browser" function (stfu-ok passes its SystemBrowser); so the module needs neither Spring nor AWT.
  The FXML views get their controllers from the component itself (fx:root, as DateTimeField). Architecture: the
  rule "no JavaFX, AWT or Swing in the playlist service" (PS5 P1) then covers the service parts only (core, app,
  adapters, api, client), and a new rule allows JavaFX in playlistservice.window only.
- P2 Texts: an own bundle i18n/playlistservice-window (German base, English _en), every text from it, the same
  no-fallback rules as stfu-ok (Q135); stfu-app's i18n checks cover it. A language change (F16, X5): the host
  calls switchLanguage(locale), the component builds its views again in place and keeps its state. New German and
  English texts reviewed by the owner in the diff.
- P3 Sign-in from the desktop (Q279): the window needs the service's own OAuth client id, which the API does not
  give yet.
  (a) A new call GET /api/v1/sign-in (with the access key) answers {clientId, scope}; it is an addition, so the
  API version stays 1 (PS5 P11); the client port gets signInData(). The window then always uses the client the
  service redeems with, whatever machine it runs on.
  (b) The host passes the client id (stfu-ok's built-in one, R3); a service configured with another client then
  refuses every code. Recommendation: (a).
- P4 The loopback receiver: stfu-ok's LoopbackReceiver (E3, Q101: 127.0.0.1, random port, "state" checked,
  finishable by a pasted address, cancellable) is needed here too.
  (a) Refactoring: it moves without its Google interface into a new small module stfu-oauth-loopback (package
  ink.stroh.stfuok.oauth, no dependency, like stfu-os-secrets) with a PKCE helper (S256, 64-character
  verifier); stfu-adapter-youtube wraps it in the library's VerificationCodeReceiver as before.
  (b) A second, own receiver in the window module. Recommendation: (a), one copy of security code.
  The authorization address: accounts.google.com/o/oauth2/v2/auth with client_id, redirect_uri, response_type
  code, scope (from P3), code_challenge and S256, a random state, access_type offline, prompt consent. Only code,
  verifier and redirect URI go to the service; nothing is logged.
- P5 Status line (Q287): the address, the service's version and the connection state: "Verbunden",
  "Verbinde ...", "Nicht erreichbar", "Zertifikat unbekannt", "Zertifikat geändert", "Zugangsschlüssel falsch",
  "Version des Playlistservice passt nicht" (Q295), "Adresse ungültig", each with the detail where it helps, and
  "Erneut verbinden". Accepting a certificate or entering a key happens in the host's settings (PS7b); the
  component offers a host callback "Einstellungen öffnen" when the host gives one.
- P6 Loading and refresh: on open testConnection, then channels and tasks; after every change the affected list is
  read again; while the window is shown the tasks are read again every 60 s (injected scheduler), so the timer's
  results appear; "Aktualisieren" reads at once. Client calls run on the worker, one at a time, never on the
  JavaFX thread; results change the view models on the JavaFX thread only. A failed call shows its text (P8) and
  sets the status line when it is a connection error.
- P7 Tabs and dialogs:
  - "Kanäle": list with title, YouTube channel id and "(Anmeldung erforderlich)" when needsSignIn; "Kanal
    verknüpfen ..." (P3, P4; also for a channel that needs sign-in again: linking it again signs it in),
    "Verknüpfung lösen" after the question "Kanal <title> und alle seine Aufgaben entfernen?".
  - "Aufgaben": filters Kanal (Alle or one), Status (Alle, Offen, Erledigt, Fehlgeschlagen), Text (in video and
    playlist titles), Von and Bis (dates, whole days in the system zone); table Video (title, else id), Playlist
    (title, else id), Zeitpunkt (dd.MM.yyyy HH:mm, system zone), Status, Versuche, Letzter Fehler (text of the
    code plus detail); buttons "Neu ...", "Bearbeiten ...", "Löschen" (asks), "Erneut versuchen" (Failed only),
    "Alle löschen" (the channel chosen in the filter, asks; Q285).
  - Task dialog (new and edit): Kanal (new only), Video (link or id), Playlist: an editable combo with the
    channel's playlists loaded through the service (title shown, id sent) or a typed link or id, "Sofort" or a
    date and time (DateTimeField-like, own copy in the module); "Speichern" sends create or edit with the version
    read at opening; a refusal (INVALID_VIDEO, INVALID_PLAYLIST, VERSION_CONFLICT, ...) keeps the dialog open
    with its text; a conflict also reloads the list.
  - "Einstellungen" (Q309): Protokollstufe (TRACE..ERROR), "Einrichtungsfrage beim Start" (ask, never), each with
    "wird beim nächsten Start von <Startargument/Umgebungsvariable> überschrieben" when overridden; "Speichern";
    "Neuen Zugangsschlüssel erstellen" asks first, then hands the new key to a host callback (stfu-ok stores it,
    PS7b) and says that other programs using the old key must get the new one.
- P8 Error texts: one text per client error kind (P5) and per service code (INVALID_VIDEO, INVALID_PLAYLIST,
  CHANNEL_NOT_FOUND, TASK_NOT_FOUND, VERSION_CONFLICT, SIGN_IN_FAILED, QUOTA_EXCEEDED, YOUTUBE_UNAVAILABLE,
  INVALID_REQUEST, INTERNAL) and per task error code (NOT_PUBLISHED, VIDEO_NOT_FOUND, PLAYLIST_NOT_FOUND,
  YOUTUBE_UNAVAILABLE, QUOTA_EXCEEDED, YOUTUBE_REFUSED, SIGN_IN_REQUIRED); an unknown code shows a general text
  with the code (a newer service).

Size: 2 refactorings, 1 build change and 34 items. If you prefer, PLAN.md can split it into PS7a1 (module,
texts, status line, channels with sign-in, settings: R1, R2, B1, 1-18) and PS7a2 (tasks tab, task dialog,
refresh, error texts: 19-34).

## Refactorings and build (one commit each, all tests green before and after)
- [x] R1 LoopbackReceiver and Redirect move to stfu-oauth-loopback (P4 (a)); stfu-adapter-youtube's
      VerificationCodeReceiver becomes a thin wrapper; E3's tests follow the move unchanged in content.
- [x] R2 The desktop-UI rule of PS5 P1 names the service packages (core, app, adapters, api, client) instead of
      all of playlistservice; ArchitectureRulesTest's fixtures stay green.
- [x] B1 build: the module stfu-ok-playlistservice-window in the reactor (JavaFX on its headless platform in tests).

## Module, architecture, texts (P1, P2)
- [x] 1 Architecture rules: JavaFX only in playlistservice.window among the playlist service packages; the
      window uses no stfu-ok package and no Spring (fixture tests, then production).
- [x] 2 Bundle i18n/playlistservice-window in German and English with the same keys; stfu-app's i18n checks
      cover it.
- [ ] 3 switchLanguage(locale) shows every visible text in the new language and keeps lists, filters and the
      chosen tab.

## Sign-in data and receiver (P3, P4)
- [x] 4 Service: GET /api/v1/sign-in with the key answers the client id the service redeems with and the scope
      "https://www.googleapis.com/auth/youtube"; without the key 401 (MockMvc and the PS6 contract).
- [x] 5 Client port signInData() on the HTTP client and the fake (contract item).
- [x] 6 PKCE: a 64-character verifier from the unreserved characters, its S256 challenge Base64url without
      padding (RFC 7636 test vector).
- [x] 7 The authorization address holds client_id, redirect_uri, response_type=code, the scope, code_challenge,
      code_challenge_method=S256, state, access_type=offline and prompt=consent, URL-encoded.

## Status line (P5)
- [x] 8 Opening calls testConnection: "Verbunden" with address and version, "Verbinde ..." while it runs.
- [ ] 9 Each connection error kind gives its state text; a service error during work does not change the state.
- [ ] 10 "Erneut verbinden" connects again; "Einstellungen öffnen" calls the host callback and is hidden without
      one.

## Channels (P7, Q279)
- [ ] 11 The list shows title, channel id and "(Anmeldung erforderlich)" for needsSignIn.
- [ ] 12 "Kanal verknüpfen ..." reads the sign-in data, opens the dialog with the address and opens the browser
      through the host function; the redirect on the receiver links the channel with code, verifier and redirect
      URI; the list is read again and the dialog closes.
- [ ] 13 A pasted address finishes the sign-in like the redirect; a wrong state, a refused consent or a refused
      code (SIGN_IN_FAILED) shows its text and links nothing; "Abbrechen" stops the receiver.
- [ ] 14 A browser that cannot be opened leaves the address to copy with a hint.
- [ ] 15 "Verknüpfung lösen" asks with the channel's title; yes unlinks and reads channels and tasks again, no
      does nothing.

## Settings (P7, Q309)
- [ ] 16 The tab shows log level and setup question with the override hints; "Speichern" sends only changed
      fields and shows the answer; INVALID_REQUEST shows its text.
- [ ] 17 "Neuen Zugangsschlüssel erstellen" asks; yes renews, hands the key to the host callback once and shows
      the hint; no does nothing.
- [ ] 18 A failed renewal shows its text and calls no callback.

## Tasks tab (P6, P7)
- [ ] 19 The table shows video and playlist by title or id, time in the system zone, state and attempts as text,
      the last error as text plus detail.
- [ ] 20 Each filter becomes the TaskQuery (channel, state, text, from at 00:00 and to at 23:59:59.999 of the
      chosen days in the system zone); "Alle" sets nothing.
- [ ] 21 "Aktualisieren" and the 60 s refresh read the tasks with the current filter; the refresh stops while
      the window is hidden and after close.
- [ ] 22 "Erneut versuchen" is enabled for Failed only and retries with the shown version; the row is replaced.
- [ ] 23 "Löschen" asks; yes deletes with the shown version; VERSION_CONFLICT shows its text and reloads.
- [ ] 24 "Alle löschen" is enabled only with a channel in the filter, asks with its title, deletes all of it.
- [ ] 25 Buttons that need a selection are disabled without one; all actions are disabled while not connected.

## Task dialog (P7)
- [ ] 26 "Neu ..." offers the channels; choosing one loads its playlists into the combo (title shown); a failed
      load leaves the combo for a typed link or id with the error text below.
- [ ] 27 Saving sends the chosen playlist's id, or the typed text unchanged; the video as typed; "Sofort" sends
      no time, else the chosen local time as an instant of the system zone.
- [ ] 28 "Bearbeiten ..." fills video, playlist (title when known) and time from the row and sends edit with the
      row's version; the channel is fixed.
- [ ] 29 A refusal keeps the dialog open with its text; VERSION_CONFLICT also reloads the list; success closes it
      and reads the tasks again.

## Errors and threading (P6, P8)
- [ ] 30 Every service code and task error code of P8 has a German and an English text; an unknown code shows the
      general text with the code.
- [ ] 31 Client calls run on the worker executor, never on the JavaFX thread; view models change only on the
      JavaFX executor (recording executors in the model tests).
- [ ] 32 Calls of one window run one after another (a slow call delays the next, no overlap).

## Views (headless JavaFX)
- [ ] 33 The component loads its FXML views, shows the three tabs and the status line, and every control has
      its text from the bundle.
- [ ] 34 A smoke test drives the component against the fake client: link a channel, create a task, retry,
      delete; the table follows.

## CI and docs
- CI: the module's tests run in every job (headless glass, no display).
- README: the module, what the host passes, sign-in from the desktop, the tabs, refresh, error texts.
