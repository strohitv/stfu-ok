## Packaging and launching
Provide the build configuration and scripts for:
- Windows: an .exe that runs immediately, with an embedded Java runtime
  (jlink + jpackage).
- Linux: a .desktop file (and installable package if feasible) with an embedded
  runtime.
- macOS: an .app launcher with an embedded runtime, using whatever mechanism is
  correct for macOS.
- Run scripts: run.bat (Windows) and run.sh (Linux/macOS) that start the app
  using the INSTALLED Java, for development and as a fallback. They should
  check that a suitable Java version is installed and give a clear error if not.
  They must forward all command line arguments to the application.

Notes:
- jpackage can only build installers for the OS it runs on. Do not claim to
  produce a Windows .exe on Linux. Explain how to build each platform's
  artifact (for example a CI matrix on GitHub Actions) and provide that
  workflow. The matrix must also run the unit tests and the directory
  monitoring integration tests on all three operating systems.
- Build outputs (jlink runtimes, installers, executables) are never committed
  to git.
- Verify that the trimmed jlink runtime includes every module needed by Spring
  Boot, JavaFX (including FXML), Swing, the Kotlin scripting compiler, JDBC,
  the PostgreSQL driver, locale data (jdk.localedata), the Google API client
  libraries (including their HTTP and JSON dependencies), the credential store
  and any native access needed by the directory monitoring and the taskbar
  progress. Test this explicitly, because missing modules often fail only at
  runtime.
- Verify that the SQLite native library loads correctly in the packaged
  Windows, Linux and macOS builds, not just from the IDE.
- Verify FXML loading and JFXPanel embedding in the packaged Windows, Linux
  and macOS builds, not just from the IDE.
- Verify native directory monitoring, credential storage, taskbar progress,
  upload resume after a restart and the OAuth sign-in flow (including the
  local receiver for the redirect) in the packaged builds on all three
  operating systems.
- On Linux, the .desktop file (name and window class) must match what the
  taskbar progress adapter needs. Verify this.
- Check how Spring Boot packaging interacts with JavaFX (classpath versus
  module path) and choose a setup that works with jlink and jpackage. Explain
  the choice.
- Check how the launchers could support a later command line interface
  (argument forwarding, console output on Windows), as described in the CLI
  preparation section. Do not implement it now.

