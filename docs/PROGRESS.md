# Progress
Last session: 2026-12-08, step A3 done (tag step-A3), merged into main.
Output: docs/analysis/03-youtube-old.md: 14 YouTube calls (Y1-Y14), Gmail
send (G1), each with request details, error handling and the Java client
library call; OAuth flow, token storage, expiry, scopes; playlists,
categories/languages, thumbnails, detail changes.
Key findings: only quota errors are detected (other errors of thumbnail,
playlist add and details count as success); tokens, client secret and
refresh token are logged at INFO (WebService.cs:22, :76); no handling of
revoked authorization; proxy settings are ignored; a details update runs
after every upload; token expiry check is off by one minute the wrong way.
For A9: scope choice, "local data wins" on edits, Testing-mode token
lifetime, resume of a stored session URI in the Java client (unverified).
No open questions for the owner now. No code, no tests in A3.
Next step: A4 (upload pipeline, retry, quota, throttling, resume).
