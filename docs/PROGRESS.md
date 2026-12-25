# Progress
Last session: 2026-12-26: phase PS (playlist service) complete (tags step-PS6 .. step-PS10, PS8-PS10 done in a row
while the owner was away; Q321-Q332 all (a)). 2495 tests green.
Fix branch fix/watch-new-subdirectory-race (merged, CI green on all 4 jobs at the first run): the flaky
NativeDirectoryChangeSourceIT.aFileInANewSubdirectoryIsReportedWhenRecursive. Cause: on Linux a new subdirectory was
listed before it was registered, so a folder created in between was reported but never watched. Now each new
folder is registered first, then listed; a folder found both by listing and by its event is used once (no
duplicate signals). Two deterministic tests in WatchServiceDirectoryChangeSourceIT; contract IT 30 of 30 green.
Not changed: watch() itself still lists the tree before registering; a folder created during the call can stay
unwatched until the safety rescan (owner to decide whether that is worth a fix).
PS10: release-named JARs in target/release/, packaging/playlistservice/ ready files, docs/server-guide.md.
Next: phase KB (KB1 shortcut concept) after Q260-Q262.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
