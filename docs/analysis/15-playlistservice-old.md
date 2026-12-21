# 15 The old playlist service (phase PS, DEC X7)

Read from legacy-playlistservice/ (Java 11, Spring Boot 2.3, Maven, version
1.0.3-SNAPSHOT). Paths below are relative to
legacy-playlistservice/service/src/main/java/tv/strohi/stfu/playlistservice/
unless they start with a module name. The client side (old C# app, W15/W16)
is in docs/analysis/07 section 3.

## 1. What it is
A headless REST service that adds a YouTube video to a playlist at a given
time for a linked channel. It exists because YouTube cannot do that for a
scheduled (private, publishAt) video: the add waits until the video is
published. No UI of its own; the old C# app is its only client (W15/W16).
Swagger UI is included (springdoc-openapi, service/pom.xml).

## 2. Modules
- service: the Spring Boot app (playlistservice.jar), web + JPA + security.
- updater: a separate updater.jar that installs a downloaded update and
  starts the service again (updater/.../update/Main.java).
- Release: a zip with playlistservice.jar, openapi.json, updater.jar
  (service/zip.xml).

## 3. Settings and start
- config.properties in the working directory (the jar-folder lookup of
  utils/RootPathLoader.java falls back to user.dir inside a fat jar).
  Missing: an example file is written and defaults are used
  (config/SettingsLoader.java). Keys: port (10800,
  config/ServiceSettings.java:6), user, password (plain text),
  checkAtStartup, checkEach24h, downloadPreviewUpdates, loglevelRoot,
  loglevelService. Restart needed after a change.
- Start (StfuPlaylistServiceApplication.java): load settings, log them (the
  password too, :27 with ServiceSettings toString), optional update check that ends
  the process when an update is installed (:29), then Spring with
  server.port (:38).
- Database: embedded Derby in ./data, schema by Hibernate ddl-auto=update
  (service/src/main/resources/application.properties).
- Log: ./logs/playlistservice.log, daily rollover (log4j2.xml:5-6).
- No single-instance protection, no tray, no window. Runs as long as the
  process runs; the owner started it by hand or as an OS service.

## 4. Security
- Basic auth when user and password are set, otherwise everything is open
  (config/BasicConfiguration.java:40-66). Plain HTTP, no TLS. Swagger paths
  are always open.
- Accounts store client id, CLIENT SECRET, access and refresh token in the
  Derby database in plain text (datastore/model/Account.java:22-38, all
  @JsonIgnore, so not returned by the API).
- The client secret comes from the client with every new account
  (POST /accounts, youtube/AccountConnector.java:37). DEC ADD 6 forbids this.
- A Google API key is hard-coded for the update check
  (utils/ServiceUpdater.java:28). It was not removed like the C# credentials
  (value not copied here).

## 5. REST API
| Endpoint | Behavior |
|---|---|
| GET /version | implementation version, "0.0.0-SNAPSHOT" when unknown |
| GET /accounts?channelId&channelTitle | linked channels {id, title, channelId}; title is "contains" |
| GET /accounts/{id} | one account or empty body |
| POST /accounts {code, clientId, clientSecret, redirectUri} | exchanges the code at oauth2/v4/token, loads the channel (channels?mine=true), stores the account; null when it fails |
| DELETE /accounts, DELETE /accounts/{id} | deletes; German text answer |
| GET /accounts/{id}/tasks?... | filtered tasks (see 07 3.3); without a state filter only Open tasks are returned (controllers/TaskController.java:92); date filters parse ISO dates only (no time), while the old client sends date and time |
| GET /accounts/{id}/tasks/{tid} | broken: mapped as "tid}" (controllers/ITaskController.java, TaskController.java) |
| POST /accounts/{id}/tasks | needs addAt, playlistId, videoId, else empty answer (:108); sets attempts 0, state Open; addAt earlier than now+10 s becomes now+10 s (:122-124); schedules it |
| PUT /accounts/{id}/tasks/{tid} | replaces video, titles, playlist, addAt; state Open again (:186); attempt count stays; schedules again |
| DELETE /accounts/{id}/tasks/{tid} | deletes by task id, ignores the account (:204) |
| DELETE /accounts/{id}/tasks | deletes all tasks of the account |

Task: {id, videoId, playlistId, videoTitle, playlistTitle, addAt, state
Open|Done|Failed, attemptCount}. Task to account is @OneToOne
(datastore/model/Task.java:16) where @ManyToOne is meant; Hibernate may make
account_id unique (not verified by running it).

## 6. Running a task (runnable/YoutubePlaylistAddRunnable.java)
1. At start every Open task is scheduled again; an Open task without account
   is deleted (TaskController.java:45 ff.).
2. Each schedule creates its own single-thread executor that is never shut
   down (:42). A task fires at addAt.
3. On firing the task is read again; nothing happens if it is gone, not Open
   or addAt is still in the future (:56). This makes earlier schedules of an
   edited task harmless.
4. attemptCount + 1 (:64). Video (snippet, status) and playlist (snippet)
   are loaded with the account's token; the token is refreshed when it
   expired more than 60 s ago (youtube/AccountConnector.java:58, so it is
   used up to 60 s after expiry).
5. Video and playlist found: titles are refreshed. The video is added when
   it is NOT private, OR has no publishAt, OR publishAt has passed (:82).
   So a private video without a schedule is added at once, and unlisted
   videos too. Otherwise the task is moved to publishAt + 10 s (:103).
6. Add: POST playlistItems?part=snippet with playlistId and video resource,
   appended at the end, no duplicate check (youtube/PlaylistAdder.java).
   Success only on HTTP 200. Failure: retry in 5 minutes while
   attemptCount <= 12 (:91-93), then Failed. So at most 13 attempts in about
   an hour, also for errors that cannot heal (403, 404) and for quota errors.
7. Video not found or playlist not found: Failed at once (:106 ff.).
8. IOException: Failed at once (:115). But a network error while LOADING
   returns null in youtube/VideoInformationLoader.java and then throws a
   NullPointerException, which is not caught: the task is not saved, stays
   Open with the old attempt count and runs again only after a restart.
9. The task is saved.

## 7. Updates (utils/ServiceUpdater.java, updater/)
- At start (checkAtStartup) and daily at 04:xx with a random minute (:62)
  when checkEach24h: list the files of a public Google Drive folder, take
  the newest version (preview versions only with downloadPreviewUpdates),
  download the zip next to the jar, extract updater.jar, start it with
  "java -jar" and stop the service. The updater extracts everything else
  and starts the service jar again. No signature or checksum check.

## 8. Tests in the old code
Only a context-load test and an empty repository test
(service/src/test/...). No characterization basis beyond the code itself.

## 9. Gaps and defects to keep in mind for the port
- Secrets: client secret handed over, password logged, tokens in plain text,
  basic auth over plain HTTP, hard-coded API key.
- The NullPointerException in 6.8, the thread per task, the broken
  GET single task, delete ignoring the account, date-only filters.
- "Published" is decided by publishAt, not by the actual privacy: private
  videos without a schedule are added at once (6.5).
- No retry for network errors, no quota handling, no duplicate check.
- Account deletion with tasks: no cascade on the relation, so deleting an
  account that still has tasks probably fails on the foreign key.
