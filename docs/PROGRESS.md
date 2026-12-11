# Progress
Last session: 2026-12-11, step E5b done (merged, tagged step-E5b). E6 was
started on step/e6-thumbnails-playlists-categories, split into E6a
playlists, E6b thumbnails, E6c categories and languages, and blocked:
questions Q102-Q106 in docs/QUESTIONS.md (commit on the step branch, not
on main yet). Next: after the answers, record them in DECISIONS.md and
continue E6a on that branch.
Findings for E6: the old ThumbnailLoader only makes previews (queue view,
192x108 PNG in mails); the upload sends the file unchanged (SC2). Google's
thumbnails.set now allows JPEG/PNG up to 50 MiB (2 MiB for Movies videos);
playlistItems.insert documents 409 videoAlreadyInPlaylist (vs. Q51).
YouTube adapter today: VIDEO and DETAILS steps only; THUMBNAIL and PLAYLIST
are rejected; PlaylistSourcePort has only the testkit fake.
E5b: tests use TestTimer/untimedPort; mvn clean verify green.
