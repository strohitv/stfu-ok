# Progress
Last session: 2026-12-10, step E2 Credential store blocked [!] before any
code; questions Q88-Q93 in docs/QUESTIONS.md. Branch
step/e2-credential-store holds only the questions commit (merged, no tag).
Spike findings (throw-away, not committed): on this KDE desktop the Secret
Service (ksecretd) works with java-keyring 1.0.4 on its own dbus-java
4.2.1; with dbus-java 5.2.2 it fails "No available keyring backend found"
(the B1 failure). secret-service 3.0.0-alpha reads and writes, its delete
threw although the item was gone; the spike entry is removed.
Next: once Q88-Q93 are answered in DECISIONS.md, record them, set E2 back
to [ ], and continue E2 on the same branch (no test-list gate).
Last run: no Maven build this session (docs only); E1's last run was
green.
