# Progress
Last session: 2026-12-25: PS6 and PS7a done (tags step-PS6, step-PS7a, green CI on all four jobs; reruns only for
an unrelated inotify race (PS6) and a macOS job without a runner (PS7a)). Owner: no split of PS7a.
PS7a: module stfu-ok-playlistservice-window (package playlistservice.window, JavaFX + FXML, no Spring, no stfu-ok):
PlaylistServiceWindow (fx:root) with WindowContext from the host (client, address, locale, worker, fx, waiter,
zone, browser fn, Ticker, onAccessKeyRenewed, optional openSettings); open/close/switchLanguage. Models:
ConnectionModel, ChannelsModel (+SignInSession/SignInPane), TasksModel (60 s refresh), TaskDialogModel/Pane,
SettingsModel, ErrorTexts; bundle i18n/playlistservice-window (de, en). Test list docs/test-lists/PS7a.md.
New module stfu-oauth-loopback (package ink.stroh.stfuok.oauth): LoopbackReceiver (moved from stfu-adapter-youtube,
which wraps it), Pkce, ConsentAddress. Service API: GET /api/v1/sign-in {clientId, scope}; client signInData().
Architecture: desktop-UI rule names the headless service packages; window rule; i18n FXML keys per module bundle.
For PS7b: build WindowContext in stfu-ok (SystemBrowser, credential store for the renewed key, settings callback).
Next: PS7b stfu-ok integration (Gate: test list); PS7c may follow PS7a too.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264, Q270. Owner tasks: E13a release key (Q124), English notes (Q245). Main, tags F6..F18, PS1..PS7a not pushed.
