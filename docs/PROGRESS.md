# Progress
Last session: 2026-12-13, step F1 UI foundation blocked [!] (Q132-Q138).
Next: F1 once DECISIONS.md has the answers (E13b still waits for G3).
F1 questions: JavaFX 27.0.1.1 with its headless platform for tests,
new module stfu-adapter-ui, start/close behavior and stfu.ui.enabled,
one German base bundle i18n/messages with no-fallback Control plus German
texts for the existing core message keys, quality checks over all i18n/
bundles, one UiLanguage bean fixed to "de", SwingHostIT under xvfb-run.
No code changed this session; mvn -v reports Java 25.0.5.1.
OWNER (from E13a): create the release key (README "Release key and
signing"), commit only release-public-key.pem; release notes file
release-notes/release-notes-de.html is still missing.
CI: Windows/macOS runs of the updater and E12 ITs not seen yet.
