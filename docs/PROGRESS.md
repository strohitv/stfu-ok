# Progress
Last session: 2026-12-08, step B1 done (tag step-B1), merged into main.
Recorded the owner's Q2-Q20 answers in docs/DECISIONS.md first.
Build: parent pom (Spring Boot 4.2.0 parent, Java 25, Kotlin 2.5.0) with
modules stfu-core, stfu-testkit (both still empty) and stfu-app (main class,
context test renamed StfuOkApplicationIT, run by Failsafe in mvn verify).
devtools and empty metadata removed; .gitattributes; README with commands,
versions checked on JDK 25 (spike in the scratchpad, not committed) and the
native-access flags (--enable-native-access=ALL-UNNAMED for sqlite-jdbc and
JavaFX). No LICENSE (DEC Q5).
Last run: mvn clean verify green (0 unit tests, 1 IT).
Findings for later: java-keyring found no backend on this Linux (E2),
java.awt.Taskbar unsupported here (E11), JNA versions to align, Mockito to
exclude (B4). Next step: B2 (walking skeleton, Gate: test list).
