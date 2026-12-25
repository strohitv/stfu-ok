# PS8 Upload step in stfu-ok: test list (owner: accepted; DEC Q281, Q288, Q254, Q321-Q323)

The step PLAYLIST_SERVICE (skipped since C7) creates the playlist service's task for an uploaded video. Not here: the
service setup (PS9). The old app sent a second, separate playlist to its service with an account chosen per template;
DEC Q281 and Q288 replace both (deliberate differences, no characterization tests).

## Proposals (accepting the list accepts them)
- P1 Core port: the design-only PlaylistScheduleService (with PlaylistServiceAccount, ScheduledPlaylistAdd,
  PlaylistTask...) is replaced by an outbound PlaylistTaskPort: channelOf(youTubeChannelId) → service channel id or
  none; create(channel, videoId, playlistId, dueAt?) → task id; update(taskId, videoId, playlistId, dueAt?);
  delete(taskId); isDone(taskId). Results are core types: Done, NotSetUp, ChannelMissing, TemporaryFailure(reason),
  Refused(code). The adapter in stfu-adapter-playlistservice uses the PS6 client with the stored connection (PS7b);
  a fake and a contract in stfu-testkit.
- P2 Template: one playlist (Q288): sendToPlaylistService becomes the route `playlistViaService`;
  playlistServiceAccountId, playlistServicePlaylistId and playlistServicePlaylistTitle are dropped (Q281; they were
  never editable in stfu-ok). Migration V14 (SQLite, PostgreSQL); the export follows.
- P3 Queue entry: VideoDetails gains `playlistViaService` (taken from the template when queued, editable, Q321 a);
  QueueEntry gains `playlistServiceTaskId` (migration column).
- P4 Steps: PLAYLIST runs when a playlist is set and the route is direct; PLAYLIST_SERVICE when it is set and the
  route is the service. The step finds the service's channel by the entry account's channel id (Q281 a), creates the
  task with dueAt = publishAt when the video is scheduled, else none (now), and keeps the task id.
- P5 Failures: unreachable or a temporary refusal counts as a failed attempt and retries like every step (Q288 a);
  "nicht eingerichtet" and "Kanal nicht im Playlistservice" fail the entry at once with their own JobError
  (PLAYLIST_SERVICE_NOT_SET_UP, PLAYLIST_SERVICE_CHANNEL_MISSING) and texts.
- P6 Changes (Q254, Q322, Q323): a change of playlist, route or publishAt reopens PLAYLIST_SERVICE; with a task id
  an open task is updated; a done task gets a new one when the playlist changed, nothing when only the time changed;
  route "direkt" or no playlist deletes an open task and forgets the id.
- P7 UI: the playlist target editor (template editor and entry editor) gets the two routes with the Q288 texts; the
  service route shows a hint when the playlist service is not set up (PS7b settings).

## Tests
Core port, fake and adapter
- [x] 1 Contract: a linked channel is found by its YouTube channel id; an unknown one gives none.
- [x] 2 Contract: create gives a task id; update changes playlist and time; delete removes it; state tells done and
      the playlist.
- [x] 3 Contract: a connection that is not set up gives NotSetUp for every call.
- [x] 4 Adapter: client errors map to TemporaryFailure (unreachable, quota, YouTube unavailable) or Refused (code).
- [x] 5 Adapter: update reads the task's version first (PS2 P5) and edits with it.
- [x] 6 The old PlaylistScheduleService types are gone; the architecture tests stay green.
Template and entry
- [x] 7 Template: the route round-trips (repository contract, SQLite and PostgreSQL); defaults to direct.
- [x] 8 Migration V14 keeps every template and drops the three old columns (both vendors).
- [x] 9 Export: playlistViaService instead of the four old fields.
- [x] 10 Queueing takes the route from the template into the entry's details.
- [x] 11 The entry's route and task id round-trip (queue repository contract, both vendors).
Steps
- [x] 12 Direct route: PLAYLIST runs, PLAYLIST_SERVICE does not.
- [x] 13 Service route: PLAYLIST_SERVICE runs instead of PLAYLIST; no playlist: neither.
- [ ] 14 The step creates the task for the uploaded video id with the playlist and keeps the task id.
- [ ] 15 A scheduled video's task is due at publishAt; an unscheduled one is due now (no time).
- [ ] 16 The channel is found by the account's channel id (Q281).
- [ ] 17 Not set up: the entry fails at once with PLAYLIST_SERVICE_NOT_SET_UP and its text.
- [ ] 18 Channel not linked in the service: PLAYLIST_SERVICE_CHANNEL_MISSING and its text.
- [ ] 19 Unreachable: a failed attempt, retried like the other steps; after the last attempt UPLOAD_FAILED.
- [ ] 20 A done step is not run again after a restart (task id kept).
Changes (Q254, Q322, Q323)
- [ ] 21 Changing the playlist of a successful entry reopens PLAYLIST_SERVICE and updates the open task.
- [ ] 22 Changing publishAt updates the open task's time.
- [ ] 23 A done task and a new playlist: a new task, the new id is kept.
- [ ] 24 A done task and only a new time: nothing is sent.
- [ ] 25 Route switched to direct: the open task is deleted, the id forgotten, PLAYLIST runs.
- [ ] 26 Playlist removed: the open task is deleted.
UI
- [ ] 27 The playlist target editor shows "direkt nach dem Upload" and "über den Playlistservice, sobald das Video
      öffentlich ist"; the choice edits the model.
- [ ] 28 The template editor saves the route; the entry editor saves it for the entry.
- [ ] 29 The service route shows "Der Playlistservice ist nicht eingerichtet" while it is off.
- [ ] 30 New texts (German, English) and error texts; i18n checks green.
Docs
- [ ] 31 README: the step, the routes, failures and changes; PLAN ticked.
