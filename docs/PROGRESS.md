# Progress
Last session: 2026-12-24: PS4 Service YouTube adapter done (tag step-PS4 after green CI on all four jobs).
PS4: new module stfu-ok-playlistservice-youtube (GoogleYouTube implements YouTubePort): code exchange with
the window's code + PKCE verifier + redirect URI, scope "youtube" only; the token store holds only the
refresh token, access tokens in memory (refreshed explicitly: the library would swallow a failed refresh).
Failures classified per test list P6; YouTubePortContract in the testkit runs on FakeYouTube and the adapter.
Client data: STFU_GOOGLE_CLIENT_ID/SECRET (blank = unset) or stfu.playlistservice.google.client-file.
For PS5: @Import ServiceYouTubeConfiguration (no @Configuration on purpose); it needs TokenStore and Clock
beans and refuses the start without a client.
Not in PS4 (not in the port): revoking the token at Google on unlink; no real-API test.
Test list docs/test-lists/PS4.md (accepted, P1-P10). Next: PS5 Service app and API (Gate: test list).
For PS9: tokens in a user service's keyring are not found by a system service (moving them is a question).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open from before: Q260-Q271 (KB, YT, LR, H2), E13a release key and release notes (Q245).
Main and tags step-F6..F18, step-PS1..PS4 not pushed.
