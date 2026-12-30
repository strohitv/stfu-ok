# CS7a2 The Windows test JARs from the build: test list (DEC Q390 a, "Answers during CS7a")

So far the Windows test JARs were made by hand (the Windows JavaFX JARs swapped into the boot JAR).

Found while preparing (2026-12-30, Maven 3.10.2 installed): OpenJFX picks its platform JARs (`javafx-graphics-…-win.jar`
and so on) in its own POM by a profile that looks at the operating system Maven sees. The documented switch
`-Djavafx.platform=win` fails with this Maven ("recursive expression cycle in 'javafx.platform'" in OpenJFX's POM,
the transitive JavaFX JARs are then missing). A profile of our own cannot reach into OpenJFX's POM. What works:
running Maven with `"-Dos.name=Windows 11" -Dos.arch=amd64`, then `dependency:list` shows `javafx-graphics:jar:win`
and so on. Of our own poms only stfu-adapter-updater has an OS profile (it only leaves out a macOS IT). So the decided
`mvn package -Pwindows-test` alone cannot switch JavaFX (P1).

## Proposals
- P1 One command for the owner: the script `scripts/windows-test-jars.sh` runs
  `mvn -B package -Pwindows-test -DskipTests "-Dos.name=Windows 11" -Dos.arch=amd64` and then lists the three JARs.
  Options:
  - (a) the script (one command, as DEC Q390 a meant);
  - (b) only the long Maven command, written in the README;
  - (c) no OS name: the profile adds JavaFX's `win` JARs by hand to the three modules and excludes the other ones on
    every path they come in on (fragile: every new module with JavaFX needs it too).
  Recommendation: (a).
- P2 The profile `windows-test` in the three programs' poms (stfu-app, stfu-ok-mock, stfu-ok-playlistservice-control):
  the release copy is written as `target/release/stfu-ok-windows-test.jar`, `stfu-ok-mock-windows-test.jar`,
  `stfu-ok-playlistservice-control-windows-test.jar` instead of the normal name, so the normal release JARs are never
  overwritten with Windows JavaFX. (The exec JAR in target is the Windows one after such a build; the next normal
  build makes it again.)
- P3 In this build the unit tests are skipped (Windows' JavaFX cannot run on Linux; the normal build ran them); the
  profile runs only `WindowsTestJarIT` of each of the three modules, which looks into the JAR without starting it.
- P4 CI: a step in the Linux job runs the script, so it never rots (it downloads OpenJFX's Windows JARs from Maven
  Central, about 10 MB).
- P5 README: how to build them, which files go to the Windows machine and how to start them. The PROGRESS note's
  "rebuild by hand" goes.

## Tests
1. `WindowsTestJarIT` (stfu-app): `target/release/stfu-ok-windows-test.jar` exists; its `BOOT-INF/lib` holds the
   `-win` JARs of javafx-base, -graphics, -controls and -fxml, and no JavaFX JAR for Linux or macOS; its Start-Class
   is stfu-ok's.
2. The same for stfu-ok-mock (`stfu-ok-mock-windows-test.jar`, Start-Class `ink.stroh.stfuok.mock.StfuOkMockApplicationKt`).
3. The same for the control program (`stfu-ok-playlistservice-control-windows-test.jar`, its Start-Class).
4. The normal build is unchanged: the existing `ReleaseJarIT`s of the three modules pass, and it writes no
   `*-windows-test.jar`.
5. CI (P4): the script's step ends green and lists the three JARs.

## Findings while building (2026-12-30)
- With the Windows OS name, Maven's test plugins start the test JVM through `cmd.exe`, which Linux has not. A second,
  normal Maven run with only the test goals worked here but failed on CI (CI run 52721262426: with `-pl` and no
  lifecycle, the other modules were looked up in the local repository, which is empty there). So the script runs once,
  with `-DforkCount=0`: the tests run inside Maven's JVM, whose working folder is the project's, so `WindowsTestJarIT`
  takes the module's folder from `basedir`.
- The control program's Start-Class differs between Maven runs on this machine (`ControlApplication` or
  `ControlApplicationKt`; CI's Maven 3.9 writes the latter); Spring Boot's launcher starts `ControlApplicationKt.main`
  from either (seen in a headless start). Its `WindowsTestJarIT` takes both.
- Test 4: the normal build's `ReleaseJarIT`s pass after a Windows build; a check that no `*-windows-test.jar` exists
  would fail after any earlier Windows build in the same folder, so it was left out.

