# Progress
Last session: 2026-12-09, step C15 done (tag step-C15), after C14.
C15 (ADD 6, DEC Q50-Q52): Playlist model, account-scoped PlaylistRepository
(in memory), outbound PlaylistSourcePort (fake), inbound PlaylistPort
(playlists READ, refresh CHANGE_CONFIGURATION; failures keep the cache,
are logged, codes YOUTUBE_QUOTA_EXCEEDED, ACCOUNT_AUTHORIZATION_REQUIRED,
PLAYLISTS_NOT_LOADED). PLAYLIST step skips empty ids; Q51 re-add pinned.
Playlist service: PlaylistScheduleService port and PlaylistServiceSettings
(off) only; PLAYLIST_SERVICE step always skipped (pinned).
Still to wire (Q50): refresh at start for every account and right after
a sign-in, once accounts and sign-in exist (persistence / F3).
Later: YouTube adapter implements PlaylistSourcePort (Y12, all pages).
Next by plan order: C16 Taskbar progress service.
Last run: mvn clean verify green: 422 unit tests (403 testkit, 19 app), 13 ITs.
