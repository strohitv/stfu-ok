# Progress
Last session: 2026-12-12, step E9 done (Q113 answered (a)), tagged step-E9.
Next: E10 Native directory sources (Gate: test list).
E9: new module stfu-adapter-filesystem with NioFileSystem (FileSystemPort
on java.nio, wired as bean nioFileSystem; test fake is @Primary).
Polling stays in the core (DEC Q113); E10's selection only picks native
mechanisms and gives Failed so the core polls.
DirectoryChangeSourceContract (testkit, real temp dirs, 11 scenarios) is
proven on a test-only SnapshotDirectoryChangeSource; E10 runs it on every
native adapter. CI: Windows and macOS now run verify for stfu-testkit and
stfu-adapter-filesystem (Windows deny-ACL and DOS hidden fixture not yet
seen running; check the first CI run).
Still open: no PathRules, SchedulerPort, DirectoryChangeSource beans in
production; refresh at start for every account not wired.
mvn clean verify green (unit 555+89+5+6+7+38+49+129+20+28, IT 11+68+12+7+4+37).
