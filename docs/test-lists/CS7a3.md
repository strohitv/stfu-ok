# CS7a3 The playlist service mock JAR: test list (DEC Q392 a, "Answers during CS7a")

Read in the code (2026-12-30): the service's only Google part is the `YouTubePort` (`GoogleYouTube`, wired by
`ServiceYouTubeConfiguration`, which also refuses the start without Google client data). Its full-app ITs already
start the real service with `PlaylistService.application(FullAppTestConfiguration::class.java)`, whose `@Primary`
beans put `FakeYouTube` in place of Google and the token file in place of the OS secure storage. A channel is linked
by `ChannelPort.link(LinkRequest)`: the window does Google's sign-in in the browser (stfu-oauth-loopback) and hands
the code to the service, which redeems it at Google. The instance folder (`ServiceFolder`, default
`stfu-ok-playlistservice` in the app data directory) holds the database, the token file, the log and the lock. The
service has no JavaFX, so one JAR runs on every system.

## Proposals
- P1 The module `stfu-ok-playlistservice-mock` (package `ink.stroh.stfuok.playlistservice.mock`), depending on
  stfu-ok-playlistservice-app and stfu-ok-playlistservice-testkit: its main starts
  `PlaylistService.application(MockServiceConfiguration::class.java)`, as the full-app ITs do. `mvn package` builds
  `target/release/stfu-ok-playlistservice-mock.jar` (exec JAR and copy, as CS7a1). Never part of a release: an
  architecture test, and the service's `ReleaseJarIT` checks that its exec JAR holds neither the mock nor its testkit.
- P2 `MockYouTube` (the `@Primary` `YouTubePort`); nothing leaves the computer:
  - a link (any code) gives the test channel "stfu-ok Testkanal (Mock)", id "UC-stfu-ok-mock" (the same as in
    stfu-ok's mock);
  - its playlists are "Testplaylist 1" to "3" (ids "PL-stfu-ok-mock-1" to "3", as in stfu-ok's mock);
  - every video id is a known video ("Mock-Video <id>"); one of the three playlists is known, any other id is not;
  - a playlist holds a video once it was added; adding succeeds at once.
- P3 The test channel from the start: when the service is ready and no channel is linked, the mock links the test
  channel through `ChannelPort.link` (a made-up code), so its playlists can be chosen and a task with "Sofort" runs
  at once. With the channel there (a later start), nothing is linked again.
- P4 The real start needs Google client data; the mock hands made-up ones as defaults ("stfu-ok-mock-client"), so it
  starts without any; given ones still win (they are never used: no call goes to Google).
- P5 Its own data, so a real service is never touched: the default instance folder is `stfu-ok-playlistservice-mock`
  beside the real `stfu-ok-playlistservice` (database, token file, log, settings, lock); `--stfu.playlistservice.folder=`
  wins. The tokens go to the token file in that folder, never to the OS secure storage (as the full-app ITs).
- P6 No setup question: the mock never asks to set itself up as a user or system service (the real start asks first,
  PS9); its main leaves that step out.
- P7 A limit: "Kanal hinzufügen" in the playlist service window does Google's sign-in in the browser on the window's
  side, which a service mock cannot replace; with the made-up client id Google shows an error page. The test channel
  is there from the start instead. Options:
  - (a) accepted and written in the README;
  - (b) also a mock of the window's sign-in, in stfu-ok-mock and in a mock of the control program (DEC Q392 a said
    the control program needs none): a bigger step.
  Recommendation: (a): every window can still be checked with the test channel.
- P8 How it is used (README): the control program's settings "Der Playlistservice auf diesem Computer" with the
  mock's folder and `stfu-ok-playlistservice-mock.jar` (the control program then starts and stops it), or the mock
  started by hand and "Ein anderer Playlistservice" with its address and access key, in the control program or in
  stfu-ok(-mock). The same JAR runs on Windows (no JavaFX), so CS7a2's script needs no fourth JAR.

## Tests
Unit tests (stfu-ok-playlistservice-mock):
1. `MockYouTube`: a link gives the test channel; its playlists are the three; any video id is known; one of the three
   playlists is known, another id is not; a playlist holds a video only after it was added.
2. `MockServiceStart` (P3): with no channel the test channel is linked (a real `ChannelService` over the testkit's
   in-memory parts); with the channel there, nothing is linked again.
3. `MockServiceData` (P4, P5): the default instance folder is `<app data>/stfu-ok-playlistservice-mock` on Windows,
   macOS and Linux; a given folder wins; the made-up client data are set only where none are given.

Integration and architecture:
4. `PlaylistServiceMockIT`: the mock starts (a temp folder, a free port), its `YouTubePort` is `MockYouTube`, the
   test channel is listed with its three playlists, and a task "Sofort" for one of them ends done.
5. `ReleaseJarIT` (mock): `target/release/stfu-ok-playlistservice-mock.jar` has the same bytes as its exec JAR and the
   mock's Start-Class.
6. The service's `ReleaseJarIT`: its exec JAR holds neither stfu-ok-playlistservice-mock nor the testkit; an
   architecture test: no class outside `ink.stroh.stfuok.playlistservice.mock` depends on it.
