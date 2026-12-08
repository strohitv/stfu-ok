# 03 YouTube, Google accounts and Gmail in the old app (step A3)

Source: legacy-csharp/ (read-only). Paths relative to it; Svc =
STFU.Lib.Youtube.Services, Steps = STFU.Lib.Youtube/Upload/Steps. Secrets are
never quoted, only file:line. Pipeline order, retry and resume rules belong
to A4; this document covers the calls themselves.

Library names below refer to Google's Java client libraries (generated
service `google-api-services-youtube` v3 and `google-api-services-gmail` v1,
on top of `google-api-client`, `google-http-client` and
`google-oauth-client`). Exact artifacts and versions are chosen and pinned in
A9/B1; facts marked "verify" were not confirmed against current docs.

## 1. API operations

### 1.1 How the old app talks to Google

- Every call is a hand-written HttpWebRequest, sent by Svc/WebService.cs.
  The response body (or one header) is returned as a string; HTTP errors are
  caught and turned into `null` or the error body. A 308 answer returns the
  `Range` header (resume).
- Errors are detected almost only by looking for the quota error in the body
  (Svc/QuotaProblemReader.cs, class QuotaProblemHandler): HTTP 403 with
  `errors[0].domain == "youtube.quota"` and `reason == "quotaExceeded"`. Any
  other error body is not recognized (see 1.4).
- Requests set `Proxy = null` or an empty `WebProxy`, so system proxy
  settings are ignored (Svc/HttpWebRequestCreator.cs:19,
  Steps/ThrottledUploadStep.cs:31). The spec wants proxies respected:
  deliberate difference.
- Several calls also append `key=<API key>` (YoutubeClientData) to the URL
  although they send an OAuth token. Two calls append the OAuth client
  secret as `key` instead (thumbnail, Gmail), which is wrong and leaks the
  secret into URLs and logs.

### 1.2 Operation table

| # | Purpose | HTTP call | Request details | Response used | Errors handled | Java library call |
|---|---|---|---|---|---|---|
| Y1 | Auth URL | browser GET `accounts.google.com/o/oauth2/auth` | client_id, redirect_uri, scope, response_type=code, approval_prompt=force, access_type=offline (Svc/YoutubeAccountCommunicator.cs:28) | - | - | GoogleAuthorizationCodeFlow + AuthorizationCodeInstalledApp (section 2) |
| Y2 | Code to tokens | POST `www.googleapis.com/oauth2/v4/token` (form) | code, client_id, client_secret, redirect_uri, grant_type=authorization_code (:47) | access_token, refresh_token, token_type, expires_in | quota only | same flow (`newTokenRequest`) |
| Y3 | Refresh | POST `www.googleapis.com/oauth2/v4/token` | client_id, client_secret, refresh_token, grant_type=refresh_token (Svc/YoutubeAccountService.cs:67) | new access token | body contains "revoked" = revoked; empty token = wait 1 h | `Credential` refreshes itself; `TokenResponseException` on `invalid_grant` |
| Y4 | Revoke | GET `accounts.google.com/o/oauth2/revoke?token=<refresh token>` (:126) | token in the URL | ignored | none | not covered by the library: POST to `oauth2.googleapis.com/revoke` through the library's HTTP transport, inside the adapter |
| Y5 | Channel of the account | GET `youtube/v3/channels?part=snippet&mine=true&key=...` (Svc/YoutubeAccountCommunicator.cs:85) | Bearer token | `items[0].id` (account id = channel id), `snippet.title`, `snippet.country` (region) | quota only | `youtube.channels().list(listOf("snippet")).setMine(true)` |
| Y6 | Start resumable upload | POST `upload/youtube/v3/videos?uploadType=resumable&autoLevels=..&notifySubscribers=..&stabilize=..&part=snippet,status,contentDetails` (Steps/VideoUploadStep.cs:109-123) | JSON body (1.3), headers Slug (file name with non-ASCII removed), X-Upload-Content-Length, X-Upload-Content-Type (MIME by file extension) | `Location` header = session URI | quota only; a missing Location leaves no URI | `youtube.videos().insert(parts, video, InputStreamContent)` with `setNotifySubscribers`, `setAutoLevels`, `setStabilize`; `MediaHttpUploader` (verify that the last two still exist in the current revision; they are deprecated on the API side) |
| Y7 | Upload bytes | PUT session URI, whole remaining file in one request (no chunks), `Content-Range: bytes <from>-<last>/<size>` when resuming (Svc/HttpWebRequestCreator.cs, Steps/ThrottledUploadStep.cs) | throttled stream, 80 KB copy buffer, TCP keep-alive, infinite timeout | final body = video resource, `id` used | quota only | `MediaHttpUploader` with chunk size and progress listener |
| Y8 | Upload status | PUT session URI, `Content-Length: 0`, `Content-Range: bytes */<size>` (Steps/VideoUploadStep.cs:152-208) | - | 308 + `Range: bytes=0-<n>` | 404 = session gone, other non-308 = error, parse failure = restart; all three restart from byte 0 | not covered for a stored session after a restart (the Java uploader starts a new session; verify, spec/05): send through the library transport inside the adapter |
| Y9 | Thumbnail | POST `upload/youtube/v3/thumbnails/set?videoId=<id>&key=<client secret>` (Steps/ThumbnailUploadStep.cs:65-78) | raw image body, MIME by extension; skipped (counted as success) when the file does not exist | ignored except quota | quota only | `youtube.thumbnails().set(videoId, FileContent)` |
| Y10 | Add to playlist | POST `youtube/v3/playlistItems?part=snippet` (Steps/AddToPlaylistStep.cs:27) | `{snippet:{playlistId, resourceId:{kind:"youtube#video", videoId}}}`; skipped when off or no playlist id | ignored except quota | quota only | `youtube.playlistItems().insert(listOf("snippet"), PlaylistItem)` |
| Y11 | Change details | PUT `youtube/v3/videos?part=snippet,status` (Steps/ChangeVideoDetailsStep.cs:25) | same body as 1.3 with `id`; no prior read | ignored except quota | quota only | `youtube.videos().update(listOf("snippet","status"), video)` |
| Y12 | List playlists | GET `youtube.googleapis.com/youtube/v3/playlists?part=snippet&maxResults=50&mine=true[&pageToken]&key=...` (Svc/YoutubePlaylistCommunicator.cs:28), all pages | Bearer token | id, snippet.title, snippet.publishedAt | quota only (throws) | `youtube.playlists().list(listOf("snippet")).setMine(true).setMaxResults(50).setPageToken(..)` |
| Y13 | Categories | GET `youtube/v3/videoCategories?part=snippet&hl=<UI culture>&regionCode=<channel country or "de">&key=...` (Svc/YoutubeCategoryService.cs:69) | Bearer token | only `snippet.assignable == true`: id, title | quota only; missing items = empty list | `youtube.videoCategories().list(listOf("snippet")).setRegionCode(..).setHl(..)` |
| Y14 | Languages | GET `youtube/v3/i18nLanguages?part=snippet&hl=<UI culture>&key=...` (Svc/YoutubeLanguageService.cs:63) | no auth header (API key only) | id, snippet.hl, snippet.name, sorted by name | quota only | `youtube.i18nLanguages().list(listOf("snippet")).setHl(..)` |
| G1 | Send mail | POST `gmail/v1/users/me/messages/send?key=<client secret>` (STFU.Lib.MailSender/MailSender.cs:30-53) | `{raw: base64url(MIME)}`, MIME built by MimeKit from a MailMessage (To, Subject, HTML body; no From, Gmail fills it) | success = `labelIds` contains "SENT" | everything caught and logged | `gmail.users().messages().send("me", Message().setRaw(..))`; MIME built with Jakarta Mail or similar (A9) |
| D1 | Updater | Google Drive v3 via the .NET client library with an API key | A7 | | | A7 |

Not found in the code: no `videos.list`. The design PDF says the app "reads
videos before edit"; the code never reads a video, it overwrites snippet and
status with a PUT (Y11). Also no `playlists.insert`, no captions, no
channel selection.

### 1.3 Video body sent on upload (Y6) and on change (Y11)

Built by STFU.Lib.Youtube.Model/Serializable/SerializableYoutubeVideo.cs,
YoutubeSnippet.cs, YoutubeStatus.cs:

| Field | Source | Default / rule |
|---|---|---|
| id | video id | only meaningful for Y11 |
| snippet.title | Title | - |
| snippet.description | Description | - |
| snippet.tags | Tags | - |
| snippet.categoryId | Category.Id | 20 (Gaming) if none (:22) |
| snippet.defaultLanguage | DefaultLanguage.Hl | "de-de" if none (:24) |
| snippet.defaultAudioLanguage | same value as defaultLanguage | always sent with it |
| status.privacyStatus | Privacy | public, unlisted, private |
| status.embeddable | IsEmbeddable | - |
| status.license | License | youtube, creativeCommon |
| status.publicStatsViewable | PublicStatsViewable | - |
| status.publishAt | PublishAt, local time with offset, format `yyyy-MM-ddTHH:mm:ss.ffffzzz` | sent only when set (:34-35); the UI allows it only for private |
| query notifySubscribers, autoLevels, stabilize | Video flags | Y6 only |

`part` includes contentDetails but no contentDetails field is sent. Nothing
about "made for kids" (selfDeclaredMadeForKids) is sent; the spec says not to
add features, so A9 lists it as an open point only if the API requires it.

### 1.4 Errors, quota tricks and workarounds

- Quota: detected per response (403 youtube.quota/quotaExceeded). The upload
  steps set `QuotaReached` on the job status; the services throw
  QuotaErrorException (sign-in shows "Account kann heute nicht verbunden
  werden!"). Waiting until the next day: A4.
- Multi-client trick (dormant): an account holds a list of accesses, each
  bound to an OAuth client with a `LimitReached` flag; token lookup skips
  clients marked as limited (Svc/YoutubeAccountService.cs:20-40). Nothing
  ever marks a client (`YoutubeClient.MarkAsReached` has no caller) and only
  one client is registered, so this never takes effect. Not ported; quota per
  project is spec/06 rule 8.
- Session gone or status error: restart the upload from 0 (Y8). See A4.
- Errors that are NOT detected: any non-quota error of Y9, Y10, Y11 counts as
  success (only quota is checked, then `FinishedSuccessful = true`), so a
  failed playlist add or detail change is silent. A failed Y5 or Y13 throws
  on `items.First()` / null items. The new adapter maps every HTTP error to
  the app's own error types (spec/05): deliberate difference.
- No exponential backoff anywhere; retry is the fixed 90 s step retry (A4).
- Secrets in logs (all at INFO, so in every normal log file):
  Svc/WebService.cs:22 logs every request body, including the token request
  bodies with auth code, client secret and refresh token; :76 and :95 log
  every response, including access and refresh tokens; QuotaProblemReader.cs:33
  logs full error bodies. Also at DEBUG: AccountPersistor.cs:45, :56, :64
  (whole accounts JSON, access tokens), MailSender.cs:21, :46 (mail body).
  The new app must not log any of these (spec, LF 2).
- Logging bug: a sent mail is logged as error "Mail was sent successfully"
  (MailSender.cs:69).
- Dead code: STFU.Lib.Youtube/YoutubeClientCommunicator.cs and
  Internal/YoutubeError.cs are not in the project file (not compiled).

## 2. Authorization, local receiver, tokens, scopes

### 2.1 Flow in the old app

1. Verwalten > Youtube-Account > "Anmelden mit Google" (W2 in 02-ui.md).
   MainForm.ConnectToYoutube builds two auth URLs with redirect
   `http://localhost:10801`: scope `youtube` only, and `youtube` +
   `gmail.send` (AutoUploader/Forms/MainForm.cs:230-231). The checkbox
   "Mailversand aktivieren" picks which one is shown and opened.
2. AddYoutubeAccountForm starts a thread with HttpServer.ListenForRedirect
   (STFU.Lib.GUI/Tools/HttpServer.cs): an HttpListener on the fixed prefix
   `http://localhost:10801/`. It answers the first request with a German HTML
   page ("Die Anmeldung wurde durchgeführt, du kannst diesen Browser-Tab nun
   schließen.") and returns the `code` query parameter. It does not check the
   path, a `state` value or an `error` parameter; a denied consent yields no
   code and the dialog stays open. A timer closes the dialog when a code
   arrived; closing the dialog stops the listener.
3. The code is exchanged (Y2). The access is stored with
   `HasSendMailPrivilegue = <checkbox state>`, not with the scopes Google
   actually granted (with granular consent a user can untick Gmail).
4. Y5 loads the channel: account id = channel id, title, country. Then
   categories and languages are loaded and cached (section 3).
5. A message box confirms; on quota error a German error box appears.

No PKCE, no `state`, deprecated `approval_prompt=force` (today `prompt=consent`),
fixed port 10801 (fails if the port is taken). An out-of-band redirect
`urn:ietf:wg:oauth:2.0:oob` exists in YoutubeRedirectUri (Code) and is used
only by the dead StandardUploader and by nothing else. Google blocked the OOB
flow for all clients from 31 January 2023 and points desktop apps to the
loopback flow, which stays supported for "Desktop app" clients (Google OOB
and loopback migration guides). So a "copy the code" sign-in is not an
option; "OAuth without a browser on this machine" stays an A9 question.

Library mapping (spec/05): `GoogleAuthorizationCodeFlow` with
`AuthorizationCodeInstalledApp` and `LocalServerReceiver` (loopback on
127.0.0.1/localhost, free port by default), access type offline, our own
`DataStore` on top of the credential store port. Add PKCE if the library
supports it (verify). Revoke (Y4) is not covered by the library.

Revoke (MainForm.RevokeAccess): sends Y4 for every access of the account
(errors ignored), removes the account, saves accounts.json. Queue entries,
templates and playlists stay.

### 2.2 Token storage

- File ./settings/accounts.json (AccountPersistor), plain JSON, written in
  place. Per account: Id (channel id), Region, Title, and a list `Access`
  with AccessToken, RefreshToken, TokenType, ExpirationDate (local time),
  NextRefreshAllowed, HasSendMailPrivilegue, ClientId
  (STFU.Lib.Youtube.Model/YoutubeAccount.cs, YoutubeAccountAccess.cs).
- On load, accesses whose ClientId is not a registered client are dropped
  (AccountPersistor.cs:60-68), so changing the built-in client id silently
  logs the user out.
- New app: tokens only through the credential store port, one entry per
  account; no import of old tokens (LF 2). Channel id, title and region are
  ordinary account data in the database.

### 2.3 Expiry and refresh

- `IsExpired` is `ExpirationDate + 1 minute < now`, so a token is still used
  up to one minute AFTER it expired (YoutubeAccountAccess.cs). Bug; the
  library refreshes ahead of expiry.
- Every call fetches a token through GetActiveToken
  (Svc/YoutubeAccountService.cs:20-40): first valid access, else refresh the
  first expired one (Y3) and retry. A refresh answer containing "revoked"
  ends the loop; an answer without a token blocks refreshing for one hour
  (NextRefreshAllowed, :98).
- With no valid token the calls go out with an empty Bearer value and fail.
  There is no "authorization required" state, no message and no re-sign-in
  prompt; 401 responses are not recognized anywhere. The spec requires a
  clear message and a way to sign in again (spec/06): deliberate
  improvement.
- Upload steps fetch a fresh token right before finishing a request
  (Steps/VideoUploadStep.cs:61, ThumbnailUploadStep.cs:46) because a long
  upload can outlive the token.

### 2.4 Scopes

| Scope (GoogleScope) | Requested | Used for |
|---|---|---|
| `https://www.googleapis.com/auth/youtube` (Manage) | always | all YouTube calls |
| `https://www.googleapis.com/auth/gmail.send` (SendMail) | only with the mail checkbox | G1 |
| youtube.force-ssl, youtube.readonly, youtube.upload, youtubepartner, youtubepartner-channel-audit | never (enum values only) | - |

`youtube` covers upload, thumbnails, playlists and video updates. A narrower
set (for example `youtube.upload` plus what playlist items need; check the
scopes accepted per method) is an A9 decision.
Mail permission can only be added by revoking and signing in again (hint
text in W6/C3). `gmail.send` is a sensitive (not restricted) scope: it needs
Google's OAuth app verification for public use, but no annual security
assessment. Apps left in "Testing" status reportedly get refresh tokens that
expire after 7 days for external users (not confirmed in current docs,
verify in A9). Impact for the owner: either verify the app with both scopes
or accept weekly re-sign-in during testing. The same applies to the
`youtube` scope, which is also sensitive (verify).

### 2.5 Clients and secrets

- One built-in OAuth client (id, secret, name) and a YouTube API key, hard
  coded in STFU.Lib.Youtube.Model/YoutubeClientData.cs:5-15 (redacted). The
  new app loads client id and secret from configuration (spec/05).
- The secret is also sent to the playlist service (PlaylistServiceForm.cs:172-178,
  together with an auth code for a second sign-in made with
  AddYoutubeAccountForm without mail checkbox). ADD 6: never again; the
  playlist service needs a redesign of this handover.
- The secret is put into URLs as `key` (ThumbnailUploadStep.cs:68-71,
  MailSender.cs:31). Not ported.

## 3. Playlists, categories, languages, thumbnail, detail changes

### 3.1 Playlists

- List (Y12): all pages of the channel's own playlists (mine=true), stored
  as id, title, publishedAt in ./settings/playlists.json (PlaylistPersistor)
  and in the playlist container.
- When: at every app start if an account exists (MainForm.cs:648, the whole
  list is replaced; a quota error here is not caught), and on "Playlists
  aktualisieren!" in W11 (RefreshPlaylistsForm.cs:30-41, also not caught).
  Not after sign-in. No create, rename or delete (the W11 text says these
  are planned).
- Choice: templates and the video editor offer the cached playlists by title
  (EditVideoGrid.RefreshPlaylists); the video stores AddToPlaylist and
  PlaylistId.
- Add (Y10): pipeline step after the details change, skipped when
  AddToPlaylist is off or PlaylistId is empty. Errors other than quota are
  ignored. Changing AddToPlaylist or PlaylistId after the upload queues the
  step again (JobUploader.cs VideoPropertyChanged), which adds the video to
  the new playlist without removing it from the old one, and a second add to
  the same playlist creates a duplicate entry. A4 decides whether the new
  pipeline keeps that.

### 3.2 Categories and languages

- Loaded only right after a successful sign-in (MainForm.ConnectToYoutube:
  LanguageCategoryLoader), then saved to ./settings/categories.json and
  languages.json and loaded from there at every start. Never refreshed
  afterwards; a static `loaded` flag also prevents a second load in the same
  process (Svc/YoutubeCategoryService.cs, YoutubeLanguageService.cs).
- Categories (Y13): region = the channel's country, "de" when unknown; `hl` =
  current Windows UI culture, so names come in the OS language; only
  assignable categories. Languages (Y14): `hl` = UI culture, sorted by name.
- Fallbacks without an account: 14 hard-coded categories with German names
  (ids 1, 2, 10, 15, 17, 19, 20, 22-28) and about 80 hard-coded languages
  with German names (same files, StandardCategories, StandardLanguages).
- Defaults when a video has none: category 20, language "de-de" (1.3).
- New app (spec/12 i18n is later): `hl` should follow the app's UI
  language, not the OS (A9). The cache becomes account-scoped data.

### 3.3 Thumbnail upload

- Step order: video, thumbnail, details, playlist, playlist service
  (JobUploader.cs:60-64). Thumbnail path comes from the template (may contain
  placeholders, A6) or the editor.
- Y9 sends the file unchanged with a MIME type from its extension; no check
  of size, format or dimensions (YouTube accepts JPEG, PNG, GIF, BMP up to
  2 MB, verify in A9). WebP thumbnails can be chosen in the UI
  (ImageProcessor WebP plugin) but YouTube may reject them; the error would
  not be noticed (1.4).
- Missing file: the step is skipped and counts as success.
- Changing the thumbnail path after the upload queues the thumbnail step
  again.

### 3.4 Video detail changes

- Y11 always runs once right after the upload and thumbnail, even without
  edits: it sends the same snippet and status again (JobUploader.cs:62). This
  costs quota (videos.update) on every upload. Why it was done is not
  documented in the code; A4 checks whether it repairs fields the insert
  ignores (for example publishAt) before the new pipeline drops it.
- Editing a job (W5) changes the video object; a change of title,
  description, category, language, embeddable, license, privacy, public
  stats, publishAt or thumbnail path queues the details or thumbnail step.
  Tags are not watched (TODO in JobUploader.cs:36). notifySubscribers,
  autoLevels and stabilize cannot be changed after the upload (insert
  parameters only).
- Y11 overwrites snippet and status completely from local data, with no
  read first. Anything the user changed in YouTube Studio in the meantime
  (for example tags or description) is overwritten. The new adapter should
  keep this "local data wins" rule unless the owner decides otherwise
  (listed for A9).
