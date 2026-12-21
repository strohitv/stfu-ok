# Progress
Last session: 2026-12-21: PS3 Service persistence done (tag step-PS3 after green CI on all four jobs).
PS3: new modules stfu-jdbc-support and stfu-os-secrets (package ossecrets: .gitignore ignores "secrets/"),
shared with stfu-ok; stfu-ok-playlistservice-persistence (instance folder stfu-ok-playlistservice,
playlistservice.db or PostgreSQL via stfu.playlistservice.database.* / database.properties, schema V1,
backups) and stfu-ok-playlistservice-credentials (OS store probed at start, else owner-only
tokens.properties). Architecture rule: playlist service uses no stfu-core or stfu-ok adapter.
For PS5: ServicePersistenceConfiguration and ServiceCredentialsConfiguration have no @Configuration on
purpose (stfu-ok's scan picked them up); @Import them, provide a Clock bean, and keep Spring Boot's Flyway
auto-configuration from migrating the service DataSource a second time.
For PS9: tokens in a user service's keyring are not found by a system service (moving them is a question).
Test list docs/test-lists/PS3.md (accepted, P1-P11). Next: PS4 YouTube adapter (Gate: test list).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Main and tags step-F6..F18, step-PS1..PS3 not pushed.
