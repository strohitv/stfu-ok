# BUG7 Tests never use the real data folder (owner 2027-01-02)

During RN3 (2027-01-01 20:45) a test run of stfu-ok-app, whose test config still had the old key, did not set its
own database file. The app fell back to the real default, `~/.local/share/stfu-ok/stfu-ok.db`, and wrote a database
and log lines there (the database was deleted on the owner's word; the log lines stay).

## Proposal
- P1 Every default data folder (app, mock, playlist service, control program) comes from `ApplicationDataDirectory`:
  `%APPDATA%` on Windows, `$XDG_DATA_HOME` or `~/.local/share` elsewhere, `~/Library/Application Support` on macOS.
  Maven's test runs (Surefire and Failsafe, root pom) set `XDG_DATA_HOME` and `APPDATA` to
  `target/test-data-home` of the module. A test that forgets its own folder then writes below `target/`. On macOS the
  folder comes from the home folder, which the tests keep (Testcontainers and others read it); CI's macOS runners are
  thrown away after each run.

## Tests
1. `TestDataHomeTest` (stfu-ok-app, Surefire): the default application data directory of the test run is below the
   module's `target/` (not on macOS).
2. `TestDataHomeIT` (stfu-ok-app, Failsafe): the same for the integration tests, where the fall-back happened.
