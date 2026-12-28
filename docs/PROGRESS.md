# Progress
Last session: 2026-12-28: AC5 done (tag step-AC5, DEC Q370 a; AC5b at the end of phase YT). BUG1 started and is [!]:
the cause is in docs/test-lists/BUG1.md (on Plasma 6.8.3 Wayland no click reaches AWT's XEmbed tray icon through
xembedsniproxy; checked with a throw-away spike, never committed). Q371 asks how to fix it (recommended: an own
StatusNotifierItem tray on Linux through the existing dbus-java 5.2.2). After the answer: BUG1's test list (Gate:
test list), on branch step/BUG1-kde-tray.
Order (owner 2026-12-28): BUG1, CS (CS3 next, Gate: test list), TI, MG, YT without YT4 (AC5b at its end), G, YT4,
LR, H.
Test JARs (stfu-app/target/stfu-ok-windows-test.jar, stfu-ok-playlistservice-control/target/
stfu-ok-playlistservice-control-windows-test.jar) are from before K2; rebuild them for AC5b (a clean build deletes
them; swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264, Q371. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
