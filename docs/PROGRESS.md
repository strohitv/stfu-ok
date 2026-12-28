# Progress
Last session: 2026-12-28: AC5 done (tag step-AC5; AC5b at the end of phase YT). BUG1 done as the analysis (tag
step-BUG1, cause in docs/test-lists/BUG1.md); Q371 answered (a): an own StatusNotifierItem tray on Linux, split
into BUG1a (icon and click) and BUG1b (menu over com.canonical.dbusmenu).
BUG1a: test list docs/test-lists/BUG1a.md written on branch step/BUG1a-sni-icon, waiting for the owner's OK.
Order (owner 2026-12-28): BUG1a, BUG1b, CS (CS3 next), TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs (stfu-app/target/stfu-ok-windows-test.jar, stfu-ok-playlistservice-control/target/
stfu-ok-playlistservice-control-windows-test.jar) are from before K2; rebuild them for AC5b (a clean build deletes
them; swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
