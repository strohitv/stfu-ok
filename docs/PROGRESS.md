# Progress
Last session: 2026-12-12, step E9 started and blocked [!] on Q113.
Branch step/e9-polling-directory-source holds the question (not merged).
Next: answer Q113 in docs/DECISIONS.md, then continue E9 on that branch.
Q113: since C6a (DEC Q31a-e) the core polls itself through FileSystemPort
when watch() fails, so a polling DirectoryChangeSource (spec/07, plan)
would report NATIVE and duplicate the polling. Production also has no real
FileSystemPort adapter yet. Proposal (a): E9 builds the java.nio
FileSystemPort adapter with its contract on real temporary directories, a
polling-mode AutoUploader IT on real directories, and the
DirectoryChangeSource contract for E10.
E8 done before (tag step-E8): desktop notifications, README checklist for
the real tray still to be run by hand.
Still open: the refresh at start for every account is not wired.
Last mvn clean verify green at E8 (no code changed since).
