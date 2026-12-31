#!/usr/bin/env bash
# CS7a2 (DEC Q390 a): builds the Windows test JARs of stfu-ok, the mock and the control program on Linux.
# OpenJFX's POM picks its platform JARs by the operating system Maven sees, so Maven is told it runs on Windows
# (-Djavafx.platform=win fails with Maven 3.10). The unit tests are left out (Windows' JavaFX cannot run here; the
# normal build runs them); only WindowsTestJarIT looks into each JAR. The tests run inside Maven's JVM
# (forkCount=0): with the Windows name Maven would start a test JVM through cmd.exe, which Linux has not.
# Run from anywhere; it works in the project's folder.
set -euo pipefail
cd "$(dirname "$0")/.."
mvn -B verify -Pwindows-test "-Dos.name=Windows 11" -Dos.arch=amd64 -DforkCount=0 \
    -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false \
    -Dit.test=WindowsTestJarIT -Dfailsafe.failIfNoSpecifiedTests=false
ls -l stfu-ok-app/target/release/stfu-ok-windows-test.jar \
    stfu-ok-mock/target/release/stfu-ok-mock-windows-test.jar \
    stfu-ok-playlistservice-control/target/release/stfu-ok-playlistservice-control-windows-test.jar
