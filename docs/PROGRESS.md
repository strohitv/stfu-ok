# Progress
Last session: 2026-12-27/28: AC2b, AC2c, AC3, AC4 done (tags step-AC2b .. step-AC4). Q353 b, Q354 a, Q355 a, X11.
AC4: every colour named in the palettes of stfu-ui-keys (ui/palette/light.css, high-contrast.css), put on every window
by Palettes.install, following Windows' high contrast live (Palettes.forSystem); ColourLiteralsTest. Borders, boxes,
focus ring 3:1; buttons 24 wide; Reflow puts every window's content in a ScrollPane (no cut text at 200 %, checked at
640 x 512 in the system font and DejaVu Sans) and keeps the focus in view (FocusInView); tooltips stay, Esc closes.
X11 changed: "Darstellung" also offers "Hoher Kontrast" on every system (AC4b). High contrast follows the system
only on Windows (macOS, Linux do not report it).
Not checked by hand yet (owner, Windows 11): Narrator on both windows, the taskbar bar, tray and closing, Windows'
high contrast; test JARs as in AC2c (rebuild after a clean build: swap the Windows JavaFX JARs into the app JARs).
Next: AC4b (dark palette and the setting "Darstellung" with "Hoher Kontrast"; test list gate).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
