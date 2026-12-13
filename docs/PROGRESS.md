# Progress
Last session: 2026-12-13, step F1 UI foundation done (DEC Q132-Q138), tagged step-F1.
Next: F2 upload queue view (first open step; E13b still waits for G3).
F1: new module stfu-adapter-ui (OpenJFX 27.0.1.1): UiLanguage ("de"),
UiMessages (no-fallback Control, MessageFormat), FxmlViews (/ui/*.fxml,
FX thread only, SpringControllers = prototype beans), FxExecutor,
MainWindow + SwingHostFrame (JFrame+JFXPanel, window -> taskbar attach).
App: UiConfiguration, DesktopUiStart (opens when ready, stfu.ui.enabled,
close -> ApplicationExit on thread stfu-exit). Unit tests on the headless
glass platform; SwingHostIT needs a display (xvfb-run on Linux CI).
German texts for all core keys in i18n/messages; credentials bundle gone.
Checks: I18nQualityTest (stfu-app), ViewsInPseudoLocaleTest (adapter-ui).
FOUND: the app does not start outside tests (no production SchedulerPort).
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
mvn clean verify: 1309 tests green.
