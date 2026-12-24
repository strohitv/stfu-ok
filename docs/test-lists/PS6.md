# PS6 Client: test list (DEC Q275, Q277, Q278, Q292, Q295, Q307, X9; owner: accepted)

The client side of the PS5 API: a shared module with the API types and an HTTP client on java.net.http behind a
client port, used later by the window (PS7a), stfu-ok (PS7b, PS8) and the control program (PS7c). No UI, no
settings storage and no stfu-ok wiring here: the caller gives address, access key and remembered fingerprint, and
stores what the user accepts. The old service had no TLS and no client of this kind: no characterization tests.

## Proposals in this list (accepting the list accepts them)
- P1 Module stfu-ok-playlistservice-client (Q292): package ink.stroh.stfuok.playlistservice.api holds the wire
  types of PS5 P11 (moved from the app, R1) and the constants (base path /api/v1, API version 1); package
  ink.stroh.stfuok.playlistservice.client holds the port PlaylistServiceClient, its plain result types and the
  adapter HttpPlaylistServiceClient (java.net.http, Jackson 3 with the Kotlin module, both Boot-managed, no new
  dependency). The app module depends on it for the types. New architecture rule: api and client use no
  playlistservice core, app or adapter package and no Spring. stfu-core keeps its own port; PS8 bridges it.
- P2 Port operations, one per API call, blocking (callers use worker threads, never the JavaFX thread),
  thread-safe: version, testConnection, channels, link, unlink, playlists, tasks(filter), createTask,
  editTask, retryTask, deleteTask, deleteAllTasks, settings, changeSettings, renewAccessKey. Every result is
  Success(value) or Failure(error); the port never throws. Errors (sealed):
  InvalidAddress, Unreachable(reason), UnknownCertificate(fingerprint, subject), CertificateChanged(remembered,
  presented), IncompatibleVersion(serviceVersion, serviceApiVersion, clientApiVersion), AccessDenied,
  ServiceError(status, code, category, detail) for every other {code, category, detail} answer (codes passed
  on unchanged), UnexpectedAnswer(status, reason).
- P3 Connection value PlaylistServiceConnection(address, accessKey, trustedFingerprint?); toString never shows
  the key. The architecture rule noSecretsInToString also treats "accesskey" as a secret name.
- P4 Address (X9: localhost, LAN, vServer, reverse proxy): "host" or "host:port" (IPv6 in brackets) means
  https://host:<port>, default port 45892 (PS5 P4); "https://host[:port][/prefix]" is used as given (default
  443, prefix kept for a reverse proxy, trailing slash optional). Refused with InvalidAddress before any
  request: blank, "http://" or any other scheme, user info, query, fragment, port outside 1..65535.
- P5 Trust (Q277, Q307), one trust manager per connection:
  (1) the system trust with the usual host-name check: the JDK runtime's trust store (cacerts, contains
  Let's Encrypt and the public CAs); (2) else the leaf certificate's SHA-256 fingerprint (hex pairs with ":",
  upper case, exactly as the service logs it) equal to the remembered one, compared ignoring case, ":" and
  spaces; the host name is not checked then, the pin is the identity; (3) else UnknownCertificate when
  nothing is remembered (trust on first use: the caller shows the fingerprint and, when the user accepts,
  connects again with it and stores it), CertificateChanged when another one is remembered (refused, the
  caller warns). The key is sent only after the handshake succeeded; redirects are never followed; no plain
  HTTP. The system trust is a constructor seam so tests inject a test CA.
  (b) instead for (1): also the OS stores (Windows-ROOT, macOS KeychainStore). Recommendation: (a), the
  runtime's store; an own CA on a home network works through the fingerprint anyway.
- P6 Version check (Q295): before the first keyed call of a client instance GET /version (no key);
  apiVersion other than 1 gives IncompatibleVersion and no keyed call is made; a fitting answer is kept for
  the instance until a call ends Unreachable. testConnection ("Verbindung testen", PS7b) always checks the
  version, then GET /channels with the key, and answers Connected(version, apiVersion, trust: SYSTEM or
  FINGERPRINT with the fingerprint). The app version itself is only reported, not compared.
- P7 Network: connect timeout 20 s, request timeout 60 s (constructor parameters, Q99); the system proxy like
  the Updater (Q126); User-Agent "stfu-ok-playlistservice-client". Logging: DEBUG lines with method, path and
  status only; never the key, the sign-in code or the verifier.
- P8 Fake and contract (testkit, which then depends on the client module):
  (a) FakePlaylistServiceClient runs the PS2 core with the testkit's in-memory fakes (repositories, FakeYouTube,
  ManualScheduler, MutableClock) behind the port, with switches that make the next or every call fail with a
  given error (unreachable, certificate, access denied, version) for PS7/PS8 tests;
  (b) a hand-written in-memory fake that repeats the core's rules. Recommendation: (a), the same rules by
  construction. PlaylistServiceClientContract runs on the fake (unit test) and on the HTTP client against the
  real service (IT).

Size: 1 build change, 1 refactoring and 28 items.

## Build and refactoring
- [x] B1 build: the module stfu-ok-playlistservice-client in the reactor before the app (no code yet).
- [x] R1 refactoring: the wire types and constants move from app.api to the client module's api package; the
      mapping from core types (the "of" functions) stays in the app; every app test stays green unchanged.

## Module and architecture (P1, P3)
- [x] 1 Architecture rule: playlistservice.api and .client use neither the playlistservice core, app or
      adapters nor Spring (fixture test in ArchitectureRulesTest, then on production).
- [x] 2 noSecretsInToString treats "accesskey" as secret (fixture test); PlaylistServiceConnection.toString
      shows address and fingerprint, never the key.

## Address (P4)
- [x] 3 "host", "host:port", "[::1]" and "[::1]:8443" give https URLs with port 45892 or the given one.
- [x] 4 "https://example.org", "https://example.org:8443/playlistservice/" keep port (443 default) and prefix;
      the API path is appended once, with or without trailing slash.
- [x] 5 Blank, "http://host", "ftp://host", user info, query, fragment, port 0 or 65536 give InvalidAddress;
      no request is made.

## Trust (P5), against a loopback HTTPS stub with test certificates (BouncyCastle in test scope)
- [x] 6 A certificate from the injected system trust with a matching host name works without a fingerprint;
      a remembered fingerprint is then ignored.
- [x] 7 The same certificate on a host name it does not name is not system-trusted: UnknownCertificate.
- [x] 8 Not trusted, nothing remembered: UnknownCertificate with the leaf's fingerprint in the service's
      format and its subject; the stub received no request (the key never left).
- [x] 9 The remembered fingerprint matches: calls work on 127.0.0.1 and on "localhost"; lower case, without
      ":" or with spaces matches too.
- [x] 10 Another fingerprint remembered: CertificateChanged(remembered, presented); the stub received no
      request.
- [x] 11 A plain HTTP server on the address gives Unreachable, never a request in clear text; a 3xx answer
      gives UnexpectedAnswer and the redirect target is not called.
- [x] 12 Connection refused, unknown host and an answer slower than an injected short timeout give
      Unreachable with a reason; no call throws.

## Access key and version (P2, P6, Q278, Q295)
- [x] 13 Every keyed call sends "Authorization: Bearer <key>"; version sends no header.
- [x] 14 401 gives AccessDenied.
- [x] 15 The first keyed call asks GET /version first; apiVersion 2 gives IncompatibleVersion(version, 2, 1)
      and the keyed call is not made; a fitting version is asked once per instance, again after Unreachable.
- [x] 16 testConnection gives Connected with version, apiVersion and the trust kind (SYSTEM, or FINGERPRINT
      with the fingerprint), else the first failure (version check, then the key).
- [x] 17 renewAccessKey answers the new key, and the instance uses it for every later call.

## Answers (P2)
- [x] 18 Requests and answers use the shared types; instants as ISO-8601 UTC; unknown answer fields are
      ignored; a body that is not the expected JSON gives UnexpectedAnswer(status, reason).
- [x] 19 Each error answer gives ServiceError with status, code, category and detail unchanged; 204 gives
      Success(Unit).
- [x] 20 The task filter becomes query parameters: state and id repeated, instants ISO, text URL-encoded
      (spaces, "&", "ü").

## Fake and contract (P8)
- [x] 21 FakePlaylistServiceClient: the PS2 core with the in-memory fakes; a known sign-in code links a
      channel; failNext(error) and failAll(error)/healed switch connection failures.
- [x] 22 Contract, channels: none at first; link with the accepted code lists the channel; a refused code
      gives SIGN_IN_FAILED; playlists of a channel; unlink removes it; unknown channel CHANNEL_NOT_FOUND.
- [ ] 23 Contract, tasks: create by id and by link, with dueAt or now; INVALID_VIDEO, INVALID_PLAYLIST; list
      with each filter field; edit (version + 1, OPEN again); retry; delete; a stale version
      VERSION_CONFLICT; unknown TASK_NOT_FOUND; delete all of a channel.
- [ ] 24 Contract, service: version (apiVersion 1); settings read and change; an invalid level
      INVALID_REQUEST; renewAccessKey, after which a client with the old key gets AccessDenied.
- [ ] 25 The contract runs on the fake (unit test in the testkit).
- [ ] 26 The contract runs on HttpPlaylistServiceClient against the real service (IT in the app module:
      FullAppTestConfiguration, temporary instance folder, SQLite, FakeYouTube, fingerprint of tls/).

## Real service (ITs, P5)
- [ ] 27 First connection: UnknownCertificate with exactly the fingerprint the service logs; with it remembered
      the calls work; the service restarted with a new self-signed certificate gives CertificateChanged.
- [ ] 28 The service with a given PEM certificate from a test CA, injected as system trust: works without a
      fingerprint (Q307).

## CI and docs
- CI: the client's unit tests (loopback stubs) run in every job, the ITs in the ubuntu integration job.
- README: the client module, address forms, trust order and first use, version check, error kinds.
