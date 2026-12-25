# Progress
Last session: 2026-12-25: PS6, PS7a, PS7b, PS7c done (tags step-PS6..step-PS7c). PS7c CI green on all four jobs at once.
PS7c (owner: one step, Q314 c, Q313/Q315-Q320 a): module stfu-ok-playlistservice-control (package
playlistservice.control, Spring Boot non-web, runnable -exec.jar): ControlLauncher (one instance), ControlFolder,
ControlSettings(File) in control.properties, LocalService (instance folder: port, access-key, certificate fingerprint),
ServiceTarget (local or OtherService with OtherServiceKey in the OS store), LocalServiceState (lock + answer),
ControlModel (state 10 s, start via ServiceStarter/ServiceJar, stop via new POST /api/v1/stop + client stop(), logs),
ControlView + ControlSettingsPane (FXML), CloseBehaviour/ControlShell/TrayMenu/AwtControlTray, FailureNotices
(60 s, max 5, notices.properties), Autostart (XDG, LaunchAgent, Startup shortcut), ControlUiStart (desktop glue,
manual checklist in README). Shared modules: stfu-desktop-instance, stfu-desktop-notifications, stfu-os-folders;
OsPasswordEntries in stfu-os-secrets. Rules: control program and shared modules stand alone.
Next: PS8 upload step in stfu-ok (Gate: test list); PS9 then needs Q306's question in stfu-ok and the control program.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
