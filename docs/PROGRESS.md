# Progress
Last session: 2026-12-25: PS6 done (tag step-PS6, after green CI on all four jobs; the integration job needed one
rerun for a NativeDirectoryChangeSourceIT inotify race in stfu-adapter-filesystem, untouched by PS6).
PS6: module stfu-ok-playlistservice-client: package playlistservice.api (wire types, moved from the app; the app
keeps the core-to-JSON mapping), package playlistservice.client (port PlaylistServiceClient, blocking, never
throws; HttpPlaylistServiceClient on java.net.http + Jackson 3). Trust: runtime cacerts with host-name check, else
the remembered fingerprint (no host check), else UnknownCertificate / CertificateChanged; version check once per
client; testConnection for "Verbindung testen". Test list: docs/test-lists/PS6.md (accepted).
Testkit: FakePlaylistServiceClient (PS2 core + in-memory fakes, failNext/failAll/heal, withKey) and
PlaylistServiceClientContract (fake unit test + HttpClientContractIT on the real service); ClientTrustIT.
Contract tasks use far-future times: the real service's timer would run due tasks, the fake has none.
CLAUDE.md/PROMPT.md: the gate test list is shown whole in the chat (owner request, branch docs/test-list-in-chat).
Next: PS7a Playlist service window (Gate: test list). PS8 bridges stfu-core's port to the PS6 client.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Main and tags step-F6..F18, step-PS1..PS6 not pushed.
