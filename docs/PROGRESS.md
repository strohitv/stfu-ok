# Progress
Last session: 2026-12-27: AC2b, AC2c, AC3 done (tags step-AC2b, step-AC2c, step-AC3). Q353 b, Q354 a, Q355 a.
AC3: every control of both programs has a spoken name, every field a label, every tooltip is also help
(AccessibleViews.prepare and AccessibleHelp in stfu-ui-keys, called for every loaded view and component; labels name
their field with <properties labelFor="id"/>); symbol buttons named from a11y.* keys; queue entries read as
"<title>, <state>", folders as their path; counts and errors under a field are its help; 5 error texts now say how
to fix them; SensoryWordsTest. Audit (now in stfu-ui-keys' test-jar) left: 16 LOW_CONTRAST, 3 SMALL_TARGET (AC4).
Limits (JavaFX 27): no window language for screen readers, no announcements (docs/analysis/16-accessibility.md s.5).
Not checked by hand yet (owner, Windows 11): Narrator on both windows (names now), the taskbar bar, tray and
closing; test JARs as in AC2c (stfu-app/target/stfu-ok-windows-test.jar, control ...-control-windows-test.jar).
Next: AC4 (seeing: contrast, 200 %, focus, target size, high contrast, colours in palettes; test list gate), then
AC4b (dark mode and the setting "Darstellung", DEC X11).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
