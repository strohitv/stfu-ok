# Progress
Last session: 2026-12-24: PS4 and PS5 done (tags step-PS4, step-PS5, each after green CI on all four jobs).
PS5: module stfu-ok-playlistservice-app (headless Spring Boot webmvc, runnable jar with classifier "exec";
plain jar stays the artifact so stfu-app's architecture tests see it). One settings file
playlistservice.properties (replaces database.properties; args/env win), port 45892, 127.0.0.1 unless
server.reachable-from-other-computers; HTTPS only (given PEM/PKCS12 or self-signed via BouncyCastle 1.87,
fingerprint logged); owner-only access-key, Bearer on every /api/v1 call but /version; API per
docs/test-lists/PS5.md P11 (accepted). Core calls and timer on one ServiceThread; stfu-ok's scan excludes
ink.stroh.stfuok.playlistservice; test-only Spring components live in package ...playlistservice.testapp.
For PS6: client trusts the self-signed cert by fingerprint (SAN has 127.0.0.1); GET /api/v1/version open.
Next: PS6 Client (Gate: test list). PS7a may start after PS6.
For PS9: tokens in a user service's keyring are not found by a system service (moving them is a question).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Main and tags step-F6..F18, step-PS1..PS5 not pushed.
