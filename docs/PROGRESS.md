# Progress
Last session: 2026-12-11, steps E5b and E6a done, merged, tagged step-E5b
and step-E6a. E6 was split into E6a, E6b, E6c; answers Q102-Q106 are in
DECISIONS.md. Next: E6b Thumbnails (check JPEG/PNG by content, 4 B to
50 MiB, THUMBNAIL_REJECTED, Q103/Q104; previews in a new module
stfu-adapter-image with ImageIO + TwelveMonkeys, Q105), then E6c.
E6a: GoogleUploadPort runs the PLAYLIST step (playlistItems.insert; 409
videoAlreadyInPlaylist = success, logged at INFO; no video id or playlist
= Rejected without a call). GooglePlaylistSource lists every page
(mine=true, 50 per page), maps quota/401/other failures; contract
PlaylistSourceContract (testkit) for it and the fake. Bean
youTubePlaylistSource; FakeOutboundAdapters' fake is @Primary.
Still open from C15: the playlist refresh at start for every account is
not wired. mvn clean verify green (unit 538+82+5+7+38+49+98+27, IT
63+7+30, none skipped).
