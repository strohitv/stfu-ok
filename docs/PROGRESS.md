# Progress
Last session: 2026-12-10, step E2 Credential store done, merged, tagged
step-E2. Next open step: E3 YouTube authorization.
E2 built (DEC Q88-Q93): CredentialStore port (testkit fake and contract),
stfu-adapter-credentials with the Linux Secret Service client on dbus-java
5.2.2, java-keyring for Windows and macOS (its Linux backend excluded), the
encrypted fallback credentials.enc (AES-GCM, HKDF from the machine id and
user), the choosing store (probe at startup, move from the file, delete
from both), CredentialStorePort with a German notice, PostgreSQL password
as a third source, keyring architecture rule, CI with gnome-keyring.
Not seen: the Windows and macOS stores and the new CI steps (CI only).
Last run: mvn clean verify green: core+testkit 504, persistence 82, export
5, script-api 7, script 32, credentials 48, app 25 unit; ITs: persistence
63, credentials 7, app 25. None skipped.
