# Progress
Last session: 2026-12-25: PS6, PS7a-c, PS8, PS9a done (tags step-PS6 .. step-PS9a); owner away, asked for PS8, PS9a,
PS9b and PS10 in a row (Q321-Q332 all (a), test lists accepted). PS9a CI green after one rerun (Maven Central download).
PS8: route per template and entry (migrations 14, 15), core PlaylistTaskPort + ClientPlaylistTaskPort, PlaylistServiceStep
in the UploadRoutine, new JobErrors; route in the playlist target editor.
PS9a: module stfu-ok-playlistservice-setup (package playlistservice.setup): ServiceCommand (+ --stfu.playlistservice.managed),
Definitions (systemd user unit, LaunchAgent, Task XML), LinuxSetup/MacSetup/WindowsSetup (CommandRunner seam, state,
stale, start/stop), SetupQuestion (terminal, before the service starts: ServiceSetupAtStart; linger offer on Linux),
ConnectedSetupQuestion (control program ControlView and stfu-ok PlaylistServiceWindows ask for a local service);
bundle i18n/playlistservice-setup; rule playlistServiceSetupStandsAlone. PLAN: PS9 split into PS9a and PS9b.
Next: PS9b system service (items 25-40 of docs/test-lists/PS9.md), then PS10.
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
