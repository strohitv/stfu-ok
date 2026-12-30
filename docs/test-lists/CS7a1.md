# CS7a1 The stfu-ok mock JAR: test list (DEC Q376, "Answers after CS7", "Answers during CS7a": Q389 a, Q391)

Read in the code (2026-12-30): every Google part of stfu-ok is wired in `GoogleConfiguration` (stfu-app): the sign-in
(`GoogleAuthorization`, an `AuthorizationPort`), the upload (`GoogleUploadPort`), the playlists, categories and
languages, the Gmail mails; nothing outside it uses these classes. The same file also wires the account service,
which is not Google's. stfu-testkit has a fake of each port; `FakeAuthorizationPort` waits until a test completes a
sign-in, and `FakeUploadPort` until a test reports progress. stfu-app's runnable JAR is its module artifact (spring-boot
repackage without a classifier), so no other module can depend on its classes; the playlist service already has the
other way (PS10: classifier "exec", the plain JAR stays the artifact, a copy under the release name in target/release).

## Proposals
- P1 A refactoring first, no behaviour change: `GoogleConfiguration` keeps only the Google beans; the account service,
  its port and the catalogs at the start move to a new `AccountConfiguration`. So the mock replaces exactly the
  Google part.
- P2 stfu-app as the playlist service (PS10): the runnable JAR gets the classifier "exec", the plain JAR stays the
  artifact (so stfu-ok-mock can depend on it), and a copy under the release name `target/release/stfu-ok.jar`; a
  `ReleaseJarIT` checks that the copy has the same bytes as the exec JAR (as BUG2). The regular JAR's content does not
  change, only where it lies: `stfu-app/target/release/stfu-ok.jar` (README says so).
- P3 The module `stfu-ok-mock` (package `ink.stroh.stfuok.mock`), depending on stfu-app and stfu-testkit: its own
  `@SpringBootApplication` (`StfuOkMockApplication`) scans as stfu-app's, without `GoogleConfiguration`, and adds
  `MockGoogleConfiguration`. `mvn package` builds `stfu-ok-mock/target/release/stfu-ok-mock.jar` (exec JAR and copy,
  as P2). Its main starts the same way as stfu-app's (single instance, launcher).
- P4 Never in a release: an architecture test that no class outside `ink.stroh.stfuok.mock` uses it, and an IT that
  the exec JAR of stfu-app holds neither stfu-testkit nor stfu-ok-mock. Phase G packages only stfu-app.
- P5 The sign-in (`InstantAuthorization`, in the mock module, an `AuthorizationPort`): a channel sign-in completes at
  once, without a browser, with the channel "stfu-ok Testkanal (Mock)" (id "UC-stfu-ok-mock", region "DE"); a mail
  sign-in with "test@example.invalid"; "Verbindung lösen" and "Abmelden" work, and signing in again works. Its tokens
  live in memory only.
- P6 Signed in from the start: when the app is ready and no channel account is signed in, the mock signs in the test
  channel (and the mail), as a user would with "Anmelden"; on a later start, where the account is in the database
  already, it signs in that account again, so there is never a second one.
- P7 The upload (`TimedUploadPort`): the video step reports its progress every second for 10 s (10 % steps of the
  file's size) and then succeeds with a made-up id ("mock-" and a number); thumbnail, details and playlist steps
  succeed at once; a cancelled step stops; nothing leaves the computer. Its timer is injected (a manual one in tests).
- P8 Playlists: "Testplaylist 1", "Testplaylist 2", "Testplaylist 3" (FakePlaylistSource). Categories and languages:
  the fixed list of `FakeCategoryLanguageSource`. A mail notification is written to the log (recipient, subject),
  not sent.
- P9 Its own data, so a real setup is never touched (DEC Q391): the default database is `stfu-mock.db` in the folder
  `stfu-ok-mock` beside the real `stfu-ok` folder (same app data place), not in `stfu-ok` itself: the instance lock,
  the encrypted credential file and the extra JARs live beside the database, and sharing them would let the mock
  block or change the real app. The log goes to that folder's `logs`. `--stfu.database.file=` still chooses another
  file. Credentials are in memory only (nothing in the OS secure storage).
- P10 Every window's title ends with " (Mock)", also after it changes (a language switch): a window listener in the
  mock module, nothing in stfu-app.
- P11 README: the two JARs, which is which, how to start the mock; the CS7 checklist comes in CS7b.

## Tests
stfu-app (P1, P2):
1. The refactoring keeps every existing test green (no new test; P1).
2. `ReleaseJarIT` (stfu-app): `target/release/stfu-ok.jar` has the same bytes as the exec JAR.
3. The exec JAR of stfu-app holds no stfu-testkit and no stfu-ok-mock (P4).

stfu-ok-mock, unit tests:
4. `InstantAuthorization`: a channel sign-in completes at once with the test channel; the mail sign-in with
   "test@example.invalid"; after "Verbindung lösen" a sign-in works again.
5. `MockStart` (P6): with no account, the ready app signs in the test channel and the mail; with the account in the
   database, it signs in that one again and makes no second account.
6. `TimedUploadPort`: the video step reports 10 %, 20 %, ... 100 % at 1 s, 2 s, ... 10 s (manual timer) and then
   succeeds with an id starting "mock-"; the other steps succeed at once; a cancelled video step reports nothing more.
7. The playlists are "Testplaylist 1" to "3"; a mail notification writes recipient and subject to the log and sends
   nothing.
8. `MockData` (P9): the default database is `<app data>/stfu-ok-mock/stfu-mock.db` on Windows, macOS and Linux (the
   same places as `DatabaseLocation`), its log folder beside it; a given `--stfu.database.file=` wins.
9. `MockTitles` (P10): a window's title gets " (Mock)", also a title set later, and never twice.

stfu-ok-mock, integration and architecture:
10. `StfuOkMockApplicationIT`: the mock starts headless (as StfuOkApplicationIT), its `AuthorizationPort` is the
    `InstantAuthorization` and no Google bean is there; the credential store is the one in memory.
11. `ReleaseJarIT` (stfu-ok-mock): `target/release/stfu-ok-mock.jar` has the same bytes as its exec JAR.
12. Architecture: no class outside `ink.stroh.stfuok.mock` depends on it (P4).
