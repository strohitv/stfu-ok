# PS5 Service app and API: test list (DEC Q274-Q278, Q295, Q298, Q300, Q302, Q307-Q309, X9; owner: accepted)

The runnable service stfu-ok-playlistservice: a headless Spring Boot web app that wires the core (PS2), the
persistence and token store (PS3) and the YouTube adapter (PS4), runs the task timer, and offers the PS2 use cases
as an HTTPS JSON API protected by an access key. The client (PS6), the window (PS7a), the control program (PS7c)
and the service setup with its first-start question (PS9) come later. The old service's API is not kept (Q275):
no characterization tests for it, deliberate difference.

## Proposals in this list (accepting the list accepts them)
- P1 Module stfu-ok-playlistservice-app, package ink.stroh.stfuok.playlistservice.app, Spring Boot with
  spring-boot-starter-webmvc (Boot 4's name for the web starter, Q276, embedded Tomcat) and
  jackson-module-kotlin (Boot-managed); the only playlist service module with web types (new architecture
  rule). The spring-boot-maven-plugin builds the runnable jar; how it is named and shipped stays in G6.
  Headless (java.awt.headless=true), no JavaFX, AWT or Swing (architecture rule, Q302). It runs in the
  foreground until stopped; Ctrl+C or SIGTERM stops it gracefully (no new requests, the running task run
  finishes, at most 30 s).
- P2 stfu-ok's scan: stfu-ok's @SpringBootApplication gets one exclude filter for
  ink.stroh.stfuok.playlistservice.., so the service app can use normal @Configuration and @RestController
  classes; stfu-ok's existing test "no part of the playlist service is started" stays and guards it.
  (b) instead: no scanned annotations in the app, everything registered by hand. Recommendation: (a).
- P3 One settings file (Q309): "playlistservice.properties" in the instance folder holds every service key,
  the database keys of PS3 included; PS3's database.properties is replaced by it (refactoring R2; nothing
  was released, so nothing to move). Start arguments (--key=value) and environment variables (Spring's
  relaxed names, e.g. STFU_PLAYLISTSERVICE_SERVER_PORT) win over the file, in Spring Boot's usual order.
  The file is optional; a missing one is not created. (b) instead: keep database.properties and add a
  second file. Recommendation: (a).
- P4 Keys and defaults (English names, prefix stfu.playlistservice):
  - .server.port: 45892 (an arbitrary unprivileged port, not the old service's); .server.reachable-from-other-
    computers = false: false binds 127.0.0.1 only, true all interfaces (Q308, "von anderen Computern
    erreichbar" in German texts later);
  - .tls.certificate and .tls.private-key (PEM files), or .tls.keystore (PKCS12 file) with its password from
    STFU_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD or .tls.keystore-password-file (like the database password);
  - .log-level (INFO; TRACE, DEBUG, INFO, WARN, ERROR); .setup-question = ask | never (stored only; PS9
    asks the question).
  An invalid value (port, level, missing PEM half, unreadable file) refuses the start with one English
  message naming the key and the value (never a password).
- P5 Settings that change while running (Q309): log level and setup question, read and written through the
  API; a change applies at once and is written into playlistservice.properties (atomically, other keys and
  comments kept). A start argument or environment variable for the same key still wins at the next start;
  the API answer then says so ("overridden": true). Address, port, certificate and database change only in
  the file and need a restart.
- P6 TLS (Q277, Q307): HTTPS only, never plain HTTP. A given certificate (P4) is used as it is. Without one,
  the service creates a self-signed certificate at its first start: EC P-256, 10 years, CN "STFU-OK
  Playlistservice", SAN localhost, 127.0.0.1, ::1 and the host name; stored as tls/self-signed-
  certificate.pem and tls/self-signed-key.pem in the instance folder, the key owner-only (R1). Its SHA-256
  fingerprint is logged at INFO at every start (not secret; the user compares it on first use, PS6).
  Certificate creation: (a) BouncyCastle bcpkix-jdk18on, only in the app module (new dependency); (b) the
  JDK's keytool run as a process (no dependency, but the packaged runtime must contain it, G1-G3).
  Recommendation: (a).
- P7 Access key (Q278): 32 random bytes, Base64url, created at the first start in the owner-only file
  "access-key" in the instance folder; the log names the file, never the key. Every /api/v1 call except
  GET /api/v1/version needs "Authorization: Bearer <key>", compared in constant time; missing or wrong
  gives 401 ACCESS_DENIED. POST /api/v1/access-key creates a new key, writes it, answers it once, and the old
  key stops working at once. An access-key file that cannot be read refuses the start (no silent new key).
- P8 One instance per instance folder (Q274): a lock on "playlistservice.lock" in the folder; a second start
  ends at once with exit code 1 and one English message naming the folder. A taken port ends the start
  with a message naming the port and the key to change it.
- P9 Logs: English, to the console and to logs/playlistservice.log in the instance folder (10 MB per file,
  10 files kept). No access log; no request header, token, access key or password is ever logged.
- P10 Threading (PS2 P7): every use-case call and every timer run go through one single-thread executor (the
  SchedulerPort adapter uses the same thread); an API call waits for its turn, so an answer may wait while
  a task run calls YouTube. At start ServiceStartPort.start() runs once on that thread (Q300). Spring
  Boot's Flyway auto-configuration does not migrate the service database a second time (PS3 note).
- P11 API /api/v1, JSON, instants as ISO-8601 UTC text, enums by name (stable codes):
  - GET /version -> {"version": the build's version, the same as stfu-ok's (Q295), "apiVersion": 1};
  - GET /channels; POST /channels {code, codeVerifier, redirectUri} -> 201 channel; DELETE /channels/{id};
    GET /channels/{id}/playlists; DELETE /channels/{id}/tasks ("Alle löschen");
  - GET /tasks with the TaskFilter fields as query parameters (channel, state repeated, text, from, to, id
    repeated, changedAfter); POST /tasks {channel, video, playlist, dueAt?} -> 201; PUT /tasks/{id}
    {version, video, playlist, dueAt?}; POST /tasks/{id}/retry {version}; DELETE /tasks/{id}?version=;
  - GET and PUT /settings {logLevel, setupQuestion}; POST /access-key.
  Errors: {"code", "category", "detail"}; INVALID_INPUT 400, NOT_FOUND 404, CONFLICT 409,
  AUTHORIZATION_REQUIRED 422 (the YouTube sign-in, not the access key), QUOTA and TEMPORARY_FAILURE 503;
  plus ACCESS_DENIED 401, INVALID_REQUEST 400 (bad JSON, missing field, bad parameter), NOT_FOUND 404 for an
  unknown path, INTERNAL 500 without stack trace. Codes are never renamed.

Size: 2 refactorings and 31 items. If you prefer, PLAN.md can split it into PS5a (app, settings,
instance, logs, threading: R2, 1-12) and PS5b (TLS, access key, API, ITs, docs: R1, 13-31).

## Refactorings (one commit each, all tests green before and after)
- [x] R1 OwnerOnlyFiles (stfu-ok-playlistservice-credentials, now internal) becomes public, so the app
      module writes the access key and the TLS key with it; its tests stay.
- [x] R2 DatabasePropertiesFile reads playlistservice.properties instead of database.properties (P3);
      PS3's tests follow the new name; README updated in test 31.

## Module, architecture and stfu-ok's scan (P1, P2)
- [x] 1 The module builds in the reactor; architecture rules: web types (Spring web, servlet, Tomcat) only
      in ink.stroh.stfuok.playlistservice.app; no JavaFX, AWT or Swing in any playlistservice package.
- [x] 2 stfu-ok's scan excludes the playlist service; StfuOkApplicationIT's guard test stays green with
      the app module on stfu-app's test classpath.

## Settings (P3-P5)
- [x] 3 Defaults without a file; values from playlistservice.properties; a start argument and an
      environment variable win over the file.
- [x] 4 reachable-from-other-computers: false binds 127.0.0.1, true binds all interfaces.
- [x] 5 Invalid port, log level, setup question, half a PEM pair, unreadable certificate or keystore,
      wrong keystore password: the start is refused naming key and value, never a password.
- [x] 6 The settings writer changes one key atomically and keeps other keys and comments; a missing file
      is created with just that key.

## Instance, logs, start and stop (P8-P10)
- [x] 7 A second start on the same instance folder ends with exit code 1 and the folder in the message;
      another folder may run at the same time.
- [x] 8 A taken port ends the start naming the port and the key.
- [x] 9 The log file lies in logs/ of the instance folder; the access key, the certificate key and the
      Authorization header of test requests never appear in it.
- [x] 10 Single-thread executor: a use-case call and a timer run never overlap (fake gate); the scheduler
      adapter runs a task after its delay and a cancelled one never (manual clock contract, as PS2).
- [x] 11 At start tasks that became due while the service was off run once; the service database is
      migrated once (Flyway auto-configuration off).
- [x] 12 Graceful stop: a running task run finishes, then the context closes.

## TLS (P6)
- [x] 13 First start without a certificate creates the self-signed pair (EC P-256, 10 years, CN, SANs),
      the key owner-only; a second start reuses it; the fingerprint is logged at INFO.
- [x] 14 A given PEM pair and a given PKCS12 keystore are served instead (the client sees that
      certificate); no self-signed one is created then.
- [x] 15 Plain HTTP on the port gets no API answer (only Tomcat's fixed 400 "requires TLS" hint; corrected
      during the step: Tomcat does answer plain HTTP with that line).

## Access key (P7)
- [x] 16 First start creates the owner-only access-key file; later starts read it; an unreadable file
      refuses the start; the log names the file only.
- [x] 17 No key or a wrong key: 401 ACCESS_DENIED on every /api/v1 path except /version.
- [x] 18 POST /access-key answers a new key, writes it; the old key gets 401 from then on.

## API (P11), MockMvc on the core with the testkit fakes, plus one full-app IT per group
- [x] 19 GET /version: version and apiVersion 1, without a key.
- [x] 20 Channels: link (body to LinkRequest, 201 with the channel), list, playlists, unlink; a failed
      sign-in is 422 SIGN_IN_FAILED, an unknown channel 404 CHANNEL_NOT_FOUND.
- [x] 21 Tasks: create (201), list with every filter parameter, edit, retry, delete, delete all;
      version conflict 409, unknown task 404, invalid video or playlist 400 with its code.
- [x] 22 Task JSON: every field of PlaylistTask (state, attempts, titles, last error code and detail,
      times as ISO-8601 UTC); a field the core left empty is null in the JSON.
- [x] 23 Quota and temporary YouTube failures of a use case: 503 with QUOTA_EXCEEDED or
      YOUTUBE_UNAVAILABLE.
- [x] 24 Bad JSON, a missing field, a bad instant or id: 400 INVALID_REQUEST; unknown path 404; an
      unexpected exception 500 INTERNAL without a stack trace in the answer.
- [x] 25 Settings: GET gives log level and setup question with "overridden"; PUT changes the log level at
      once and writes the file; an invalid value is 400 and changes nothing.
- [x] 26 No answer and no log line contains a token, code verifier or access key (link and settings
      requests included).

## Full app (ITs, failsafe, temporary instance folder, SQLite, FakeYouTube instead of Google)
- [x] 27 The app starts with the four configurations of PS3, PS4 and P1, serves /api/v1/version over
      HTTPS on 127.0.0.1 with the self-signed certificate (java.net.http client trusting exactly that
      certificate), and stops on context close.
- [x] 28 End to end: link a channel, create a task for a public video, the timer adds it, GET /tasks shows
      it Done.
- [x] 29 Restart on the same folder: channels, tasks, access key and certificate are kept.

## CI and docs
- [x] 30 CI: the app ITs run in the ubuntu integration job; the owner-only file tests run in every job
      (Windows ACL, macOS and Linux POSIX).
- [x] 31 README: running the service (java -jar, foreground, stop), the instance folder files
      (playlistservice.properties, access-key, tls/, logs/, playlistservice.lock), every key with its
      default, the override order, TLS choices and the fingerprint, the access key and its renewal, the
      API overview with error codes.
