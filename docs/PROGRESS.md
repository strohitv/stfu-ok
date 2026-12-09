# Progress
Last session: 2026-12-09, step C18 done (tag step-C18), after C17.
C18 (ADD 10, DEC Q61-Q66, SC14): UpdatePort / UpdateService. SemVer
Version (domain); outbound ports ReleaseSource, UpdateDownloader,
UpdateVerifier, UpdateInstaller, InstalledReleaseNotes,
UpdaterSettingsRepository (fakes in testkit, FakeRunControl). Check,
install (NOW / AFTER_UPLOADS / refuse while running), cancel, release
notes at start and on demand, options. Events UPDATE_HANDED_OVER (app
must exit) and UPDATE_FAILED. Installed version: stfu.version in
application.yaml from the Maven version.
Not yet: real adapters (GitHub, verify, per-OS installer), the UI acting
on the events, the startup check call. Production context lacks these
adapter beans, like the other outbound ports so far.
Next by plan order: - [ ] **D1 SQLite and Flyway**
Last run: mvn clean verify green: 489 unit tests (470 testkit, 19 app), 16 ITs.
