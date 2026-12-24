# PS4 Service YouTube adapter: test list (DEC Q279, Q280, Q283, Q284, X9; owner: accepted)

The YouTubePort of PS2 on Google's official client library: the code exchange of a sign-in made in
the window (Q279), token refresh with the service's own copy of the app's OAuth client, the video,
playlist and playlist item calls, and the classification of every failure as temporary, quota,
permanent or revoked (Q283). Retries, waits and the quota reset stay in the core (PS2). The browser
sign-in itself is the window's part (PS7a); wiring into the running service is PS5.

## Proposals in this list (accepting the list accepts them)
- P1 New module stfu-ok-playlistservice-youtube, package
  ink.stroh.stfuok.playlistservice.adapter.youtube (inside the existing rule "Google types only in a
  youtube package"). It depends on stfu-ok-playlistservice-core and Google's YouTube, API, HTTP and
  OAuth client libraries, not on stfu-core or stfu-adapter-youtube (PS3 P1 rule).
- P2 Client data: the same OAuth client as stfu-ok (a code can only be redeemed by the client it was
  issued for). Read from STFU_GOOGLE_CLIENT_ID and STFU_GOOGLE_CLIENT_SECRET, else from the client
  JSON named by the property stfu.playlistservice.google.client-file (command line or environment,
  as any Spring property; not read from database.properties). Releases build it
  in like stfu-ok (R3, phase G). A small own reader (about 30 lines) instead of sharing
  GoogleClientSource, which lives in a stfu-ok adapter. Without a client the adapter's bean refuses
  the start with one English message naming the two variables and the property (PS5 shows it).
- P3 Credential format (opaque to the core): only the refresh token. Access tokens are kept in
  memory per channel and refreshed shortly before they expire (library default, injected clock).
  If Google returns a new refresh token, it replaces the stored one. When the stored refresh token
  changes (the channel was linked again), the cached access token is dropped.
- P4 Calls and quota cost: video = videos.list part snippet,status by id (1 unit; privacy from
  status.privacyStatus, publishAt from status.publishAt); playlist = playlists.list part snippet by
  id (1); playlists of the channel = playlists.list mine=true, 50 per page, all pages (1 per page);
  contains = playlistItems.list part id with playlistId and videoId (1, Q284); add =
  playlistItems.insert part snippet with playlistId and resourceId youtube#video, no position, so
  it is appended (50). An unknown privacy value counts as private (never added by mistake).
- P5 Link (Q279, Q280): the token request sends code, code_verifier, redirect_uri, client id and
  secret. Then channels.list mine=true part snippet gives id and title. Failures: a refused code
  (invalid_grant, expired or wrong verifier) is permanent; no refresh token in the answer is
  permanent ("offline access missing"); a granted scope list without
  https://www.googleapis.com/auth/youtube is permanent ("YouTube permission not granted"); a
  Google account without a channel is permanent. Network and 5xx are temporary.
- P6 Classification (Q283), the same for every call:
  - network failure or timeout, HTTP 5xx, 429, 403 rateLimitExceeded / userRateLimitExceeded, and
    409 (YouTube's "aborted" on concurrent playlist inserts): TEMPORARY;
  - 403 quotaExceeded / dailyLimitExceeded: QUOTA;
  - 401, a refused refresh token (token endpoint 4xx, e.g. invalid_grant) and no token stored
    for the channel (also the case of PS3 P8): REVOKED;
  - everything else (400, 403 forbidden and other reasons, 404 videoNotFound / playlistNotFound,
    playlist full): PERMANENT.
  Videos and playlists YouTube does not list (empty items) are not failures: the port returns null.
- P7 Texts: every failure reason is built by the adapter as "<status> <reason>: <YouTube's
  message>" or "<exception class>: <message>", in English; it never contains an access token,
  refresh token, authorization code, PKCE verifier or client secret (SecretText in the core stays
  the second line). The adapter logs nothing itself.
- P8 Explicit timeouts on every call (connect 20 s, read 60 s, as stfu-ok, spec/05); no retries in
  the adapter beyond the library's one refresh-and-repeat after a 401. NetHttpTransport, so the
  JVM's proxy settings apply.
- P9 ServiceYouTubeConfiguration without @Configuration (PS3 note: stfu-ok's scan must not pick
  it up); PS5 imports it. Bean: the YouTubePort, from the TokenStore, a Clock and the client data.
- P10 YouTubePortContract in stfu-ok-playlistservice-testkit (the port now has two
  implementations): FakeYouTube and the Google adapter on a fake Google transport both run it.
- Not in PS4: revoking the token at Google on unlink is not part of the port (the old service and
  the plan do not ask for it). No real-API test (only with the owner's client; could follow in YT).

## Module and architecture
- [x] 1 The module builds in the reactor; stfu-app's architecture tests see its classes; the rules
      hold (Google types only in youtube packages, no stfu-core or stfu-ok adapter).

## Client data (P2)
- [x] 2 Environment variables win; an id without a secret, a missing or unreadable file, a file
      without an "installed" client and damaged JSON each give "not configured" with the reason;
      the secret never appears in toString or a reason.
- [x] 3 The configuration bean refuses the start without a client, naming both variables and the
      property.

## Contract (P10)
- [x] 4 YouTubePortContract: known and unknown video, known and unknown playlist, the channel's
      playlists in YouTube's order, contains false then add then contains true, add appends at the
      end. FakeYouTubeContractTest and GoogleYouTubeContractTest run it.

## Link (P5)
- [x] 5 The token request carries code, verifier, redirect URI and the client data (form checked);
      the answer gives channel id, title and the refresh token as credential.
- [x] 6 Refused code, missing refresh token, missing youtube scope, no channel: PERMANENT with the
      texts of P5; network failure and 5xx at the token endpoint: TEMPORARY.

## Calls (P4)
- [x] 7 video: title, public / unlisted / private, publishAt or none; unknown privacy -> PRIVATE;
      empty items -> null; part and id parameters as in P4.
- [x] 8 playlist by id and the channel's playlists over several pages (page size 50, fewer per page
      possible); empty items -> null.
- [x] 9 contains sends playlistId and videoId and reads the items; add sends playlist, video kind
      and id and no position.

## Tokens (P3)
- [x] 10 The first call refreshes with the stored refresh token and sends the new access token; the
      next call before expiry does not refresh again; after expiry (injected clock) it refreshes.
- [x] 11 A new refresh token from Google is saved in the token store; a changed stored refresh
      token (linked again) drops the cached access token.
- [x] 12 No token stored -> REVOKED without calling Google.

## Classification (P6, P7, P8)
- [x] 13 One case per row of P6, on a video call and an add (network drop, 500, 503, 429, 409,
      403 rateLimitExceeded, 403 quotaExceeded, 403 dailyLimitExceeded, 401, token endpoint
      invalid_grant, token endpoint 500, 400, 403 forbidden, 404 videoNotFound).
- [x] 14 No failure reason of tests 5-13 contains the access token, refresh token, code, verifier or
      client secret used in the test.
- [x] 15 Every request carries the timeouts of P8; one 401 refreshes once and repeats once, a second
      401 is REVOKED.

## Wiring and docs
- [x] 16 ServiceYouTubeConfiguration gives a working YouTubePort in a small context (token store
      fake, client from a client file in a temporary folder).
- [x] 17 README: the service's client data (variables, property), the "youtube" scope only (Q280),
      what counts as temporary, quota, permanent, revoked.
