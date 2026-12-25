# Progress
Last session: 2026-12-25: PS6, PS7a and PS7b done (tags step-PS6, step-PS7a, step-PS7b). PS7b CI green on all four
jobs after two macOS reruns (no runner, cancelled without steps; the owner asked for the second).
PS7b: PlaylistServiceSettings {enabled, address, trustedFingerprint} (migration 13 drops host/port/user); key in the
credential store "playlist-service-access-key"; core PlaylistServiceConnectionPort + outbound PlaylistServiceConnector
(adapter stfu-adapter-playlistservice on the PS6 client, fake + contract in stfu-testkit); error CREDENTIAL_STORE_FAILED.
UI: settings group "Playlistservice" (PlaylistServiceGroup: test, trust question, changed-certificate warning,
Vergessen); "Verwalten" > "Playlistservice..." -> PlaylistServiceWindows (adapter.ui.playlistservice: not-set-up view,
PS7a window, SchedulerTicker, WindowBrowser, key warning). Rule: client/window only in those adapters and wiring.
stfu-app ITs run on headless JavaFX (PlaylistServiceWindowIT). Q306's question moved to PS9 (PS7b P10).
Next: PS7c (owner: one step, Q312 b, Q314 c, Q313/Q315-Q320 a, test list accepted, 46 items; the final list is
written on the PS7c branch as docs/test-lists/PS7c.md; record the answers in DECISIONS/QUESTIONS there).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main, tags F6..F18, PS1..PS7b
not pushed.
