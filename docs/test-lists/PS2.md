# PS2 Service core: test list (DEC "Answers in PS1", X9; analysis/15; owner: accepted)

New modules: stfu-ok-playlistservice-core (package ink.stroh.stfuok.playlistservice.core,
domain / application / port.inbound / port.outbound) and stfu-ok-playlistservice-testkit (fakes,
contract tests, core tests; the same pattern as stfu-core and stfu-testkit). Everything runs on
fakes with an injected clock, scheduler and random source. Times are Instants (UTC).

## Proposals in this list (accepting the list accepts them)
- P1 The service core depends on neither stfu-core nor any framework, and stfu-core does not
  depend on it: they are two programs (Q302). Small rules that both need (the quota reset) exist
  in both cores.
- P2 No per-method permissions as in stfu-core: whoever has the access key may do everything
  (Q278). Inbound ports take no CallerContext.
- P3 The quota is per Google Cloud project, not per channel: "quota exceeded" pauses ALL tasks
  of the service until the reset, not only that channel's tasks.
- P4 Failures reach the clients by polling: every task records when it last changed, and the
  task list can be filtered by "changed after" (for the notifications of Q303). No event port.
- P5 Tasks carry a version; an edit or delete based on an older version is refused with
  CONFLICT (two clients may edit at once: stfu-ok and the control program).
- P6 Unlinking a channel deletes its tasks and its tokens (the old service left them and
  probably failed on the foreign key, analysis/15 9).
- P7 The core expects one call at a time; PS5 runs the API calls and the due tasks on one
  thread. The core does no locking of its own.
- P8 Video and playlist input: an id, or a link with "v=" / "list=" (as old W16), plus
  youtu.be/<id> and /shorts/<id> links.
- P9 "Not public for 30 days" (Q282) counts from the first check that found the video not
  public and without a future publication time; a later future publishAt starts it again.
  The 7 days of temporary errors (Q283) count from the first error of an unbroken series;
  any answer from YouTube ends the series.

## Module and architecture
- [x] 1 The new modules build in the reactor; the architecture rules cover the service core:
      free of frameworks and adapter technology, no dependency between the two cores (P1),
      no secrets in toString.

## Inputs (P8)
- [x] 2 A video id, a watch link with v=, a youtu.be link and a /shorts/ link give the id;
      anything else is INVALID_INPUT.
- [x] 3 A playlist id and a link with list= give the id; anything else is INVALID_INPUT.

## Channels (Q279, P6)
- [x] 4 Linking hands code, PKCE verifier and redirect URI to the YouTube port and stores the
      channel (id, title, YouTube channel id) and the credential in the token store.
- [x] 5 Linking a channel that is already linked updates its credential and title instead of
      adding a second one, and clears "Anmeldung erforderlich" (the clearing is checked in
      test 30).
- [x] 6 A failed link stores nothing and gives the error category (AUTHORIZATION_REQUIRED,
      TEMPORARY_FAILURE, ...).
- [x] 7 Channels are listed with their state (OK or "Anmeldung erforderlich").
- [x] 8 Unlinking deletes the channel, its tasks and its credential; an unknown channel is
      NOT_FOUND.
- [x] 9 The playlists of a channel come from the YouTube port in YouTube's order.

## Tasks: create, edit, delete, list (Q285, Q286, P4, P5)
- [x] 10 Creating needs a linked channel, a video and a playlist; the time is optional (now);
      state Open, 0 attempts, version 1. A time in the past means due at once (old: now + 10 s,
      flagged difference).
- [x] 11 Editing replaces video, playlist and time, sets Open and 0 attempts, raises the version
      and reschedules (old kept the attempts, flagged).
- [x] 12 "Erneut versuchen" on a Failed or Done task: Open, 0 attempts, due now.
- [x] 13 Edit or delete with an older version is CONFLICT; an unknown task is NOT_FOUND.
- [x] 14 Deleting a task cancels its schedule; "alle löschen" deletes every task of a channel.
- [x] 15 Done and Failed tasks stay until deleted (Q285; nothing else deletes them, the list
      tests list them).
- [x] 16 Listing filters by channel, states, text in video or playlist title (contains, any
      case), time range, ids and "changed after"; sorted by time, oldest first; without a state
      filter every state is listed (old: only Open, flagged).
- [x] 17 Every change of a task (also by a run) sets its "changed at" to the clock's time
      (checked in the create, edit, retry and run tests).
- [x] 17a (found on the way) Edit and retry also forget the last error and the not-public
      days (fix commit).

## Running a task (Q282, Q284, analysis/15 6)
- [x] 18 A task runs when it is due, not before; a deleted or edited task does not run on its
      old schedule.
- [x] 19 Every run counts one attempt and refreshes the video and playlist titles.
- [x] 20 Public video, not in the playlist: added, Done.
- [x] 21 Public video already in the playlist: Done without adding (Q284, old added it again,
      flagged).
- [x] 22 Private video with a future publishAt: due again at publishAt + 10 s (as old).
- [x] 23 Private or unlisted video without a future publishAt (also a passed publishAt): due
      again in one hour (Q282; old added it at once, flagged).
- [x] 24 Not public for 30 days in a row (P9): Failed "nicht veröffentlicht"; a future publishAt
      found in between starts the 30 days again.
- [x] 25 Video not found or playlist not found: Failed at once with the reason (as old).

## Errors (Q283, P3, P9)
- [x] 26 A temporary error (network, HTTP 5xx) is retried after 1, 5, 15 and 60 minutes, then
      every hour; the last error is kept on the task.
- [x] 27 After 7 days of temporary errors in a row the task is Failed; an answer from YouTube
      in between ends the series.
- [x] 28 Quota exceeded: no task runs until the next midnight America/Los_Angeles plus 1 to 59
      random minutes; then the due tasks run; the task itself is not Failed (P3).
- [x] 29 A permanent error (forbidden, playlist not writable) fails the task at once.
- [x] 30 A revoked sign-in marks the channel "Anmeldung erforderlich"; its tasks wait without
      counting attempts and run again after the channel is linked again (item 5).
- [x] 31 An error text never contains a token or the access key (checked with a fake that puts
      a token in its error).

## Scheduling (Q300)
- [x] 32 One timer for the next due task; creating, editing and deleting move it.
- [x] 33 At start every Open task that is due runs (also tasks that became due while the
      service was off), the others are scheduled.
- [x] 34 Several due tasks run one after another, in time order.
- [x] 35 Channels that need a sign-in and the quota pause are respected at start too.

## Ports and fakes
- [x] 36 Contract tests for the channel and task repositories and the token store, run against
      the in-memory fakes (the real ones follow in PS3).
- [x] 37 Fake YouTube port with scripted answers per call (video, playlist, contains, add,
      link) used by the core tests.

## Characterization and docs
- [x] 38 Characterization tests from analysis/15 6 for the behaviour that stays: publishAt +
      10 s, missing video or playlist fails at once, titles refreshed, Open-only runs.
- [x] 39 Flagged differences listed in analysis/15 (new section "Port differences").
- [x] 40 README: modules table and a "Playlist service core" section.
