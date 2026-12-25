# Progress
Last session: 2026-12-25: PS6, PS7a-c, PS8, PS9a, PS9b done (tags step-PS6 .. step-PS9b); owner away, asked for PS8,
PS9a, PS9b and PS10 in a row (Q321-Q332 all (a), test lists accepted). PS9a and PS9b CI green after one rerun each
(Maven Central parent POM download).
PS9b: system service per OS through the admin prompt (pkexec/sudo + /etc/systemd/system with User=, osascript +
LaunchDaemon with UserName, elevated PowerShell + boot task S4U "STFU-OK Playlistservice (System)"); AdminRefused
changes nothing; switch and remove; "[s]ystemdienst" / "Systemdienst" in both questions; control program menu
"Dienst" (ControlModel.setupActions/runSetup, ServiceSetups bean, LocalService.setupCommand); smoke in
ControlProgramIT with a fake Windows runner. Full build 2484 tests green.
Next: PS10 delivery and server guide (draft test list in the PS10 session, accepted).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
