#!/usr/bin/env bash
# CS7a2 (DEC Q390 a): builds the Windows test JARs of stfu-ok, the mock and the control program on Linux.
# 1. Packaging: OpenJFX's POM picks its platform JARs by the operating system Maven sees, so Maven is told it runs on
#    Windows (-Djavafx.platform=win fails with Maven 3.10). No tests: Windows' JavaFX cannot run here, and with the
#    Windows name Maven would start the test JVM through cmd.exe. The normal build runs the tests.
# 2. The check: WindowsTestJarIT looks into each JAR, in a normal Maven run that only calls the test goals (no
#    lifecycle, so the JARs are not built again).
# Run from anywhere; it works in the project's folder.
set -euo pipefail
cd "$(dirname "$0")/.."
mvn -B package -Pwindows-test -DskipTests "-Dos.name=Windows 11" -Dos.arch=amd64
mvn -B failsafe:integration-test failsafe:verify -Pwindows-test \
    -pl stfu-app,stfu-ok-mock,stfu-ok-playlistservice-control \
    -Dit.test=WindowsTestJarIT -Dfailsafe.failIfNoSpecifiedTests=false
ls -l stfu-app/target/release/stfu-ok-windows-test.jar \
    stfu-ok-mock/target/release/stfu-ok-mock-windows-test.jar \
    stfu-ok-playlistservice-control/target/release/stfu-ok-playlistservice-control-windows-test.jar
