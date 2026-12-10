# Progress
Last session: 2026-12-10, step E2 Credential store done, merged, tagged
step-E2. Next open step: E3 YouTube authorization.
E2 built (DEC Q88-Q93): CredentialStore port (testkit fake and contract),
stfu-adapter-credentials with the Linux Secret Service client on dbus-java
5.2.2, java-keyring for Windows and macOS (its Linux backend excluded), the
encrypted fallback credentials.enc (AES-GCM, HKDF from the machine id and
user), the choosing store (probe at startup, move from the file, delete
from both), status port with German notice, PostgreSQL password source,
keyring architecture rule, CI with gnome-keyring. After E2, fix/ci-windows-macos (merged): macOS machine id command had an
invalid input redirect; Windows locked extra JARs (compiler keeps them
mapped), now scripts use copies in script-jars/. Await the next CI run.
Last run: mvn clean verify green, none skipped: unit 504/82/5/7/36/49/25
(core+testkit, persistence, export, script-api, script, credentials, app);
ITs persistence 63, credentials 7, app 25.
