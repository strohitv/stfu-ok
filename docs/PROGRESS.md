# Progress
Last session: 2026-12-25: PS6, PS7a-c, PS8, PS9a, PS9b, PS10 done (tags step-PS6 .. step-PS10): phase PS (playlist
service) complete. Owner was away and asked for PS8-PS10 in a row (Q321-Q332 all (a), test lists accepted).
CI: PS9a and PS9b green after one rerun each (Maven Central parent POM download); PS10 green after one rerun of a
flaky NativeDirectoryChangeSourceIT.aFileInANewSubdirectoryIsReportedWhenRecursive (file in a new nested folder
written before its watch was registered; pre-existing, not fixed, owner to decide).
PS10: release-named JARs in target/release/ (maven-dependency-plugin copy; ReleaseJarIT per module); fixes: the
service and the control program find their own JAR through java.class.path (the code source inside a Spring Boot
JAR has no file name). packaging/playlistservice/ ready files (systemd, OpenRC, runit, s6, dinit, SysV, FreeBSD,
launchd, Windows task UTF-16, Dockerfile + compose, nginx, Caddy) checked by ReadyFilesTest; docs/server-guide.md.
PLAN: G1, G6, E13b extended (start entry, release assets, Automatic Update of the control program). 2493 tests green.
Next: phase KB (KB1 shortcut concept) after Q260-Q262.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
