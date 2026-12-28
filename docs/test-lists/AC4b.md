# AC4b Light and dark mode: test list (owner: accepted 2026-12-28; DEC X11 with its change of 2026-12-27, Q352 a)

## Facts checked for this list (2026-12-28)
- stfu-ok keeps its UI settings in the core (UiSettings: language, noVisibleTray; stored as "ui.*" keys of the
  app_setting key/value table, so a new key needs no migration); Einstellungen > Oberfläche holds "Sprache" and
  "Kein Tray-Symbol sichtbar". The control program keeps its settings in control.properties (ControlSettings), its
  settings have a group "Sprache".
- JavaFX 27 reports the system's light or dark choice live (Platform.getPreferences().colorScheme, LIGHT or DARK)
  and Windows' high contrast ("Windows.SPI.HighContrast"); AC4 already follows the latter (Palettes.forSystem).
- AC4's palettes: light.css (the app's colours named, Modena's edges and focus darker) and high-contrast.css (for
  Windows' high contrast: the app's own colours without fills, Modena left to JavaFX's own high contrast sheet).

## Proposals
- P1 The setting "Darstellung" with "Wie das System" (default), "Hell", "Dunkel", "Hoher Kontrast":
  - stfu-ok: UiSettings gets `appearance` (stored as the new key "ui.appearance", no migration), carried by the
    settings port's view and edit; Einstellungen > Oberfläche gets "Darstellung:" (a combo box under "Sprache").
  - The control program: ControlSettings gets `appearance` (key "ui.appearance" in control.properties); its group
    "Sprache" becomes "Oberfläche" with "Sprache" and "Darstellung", as in stfu-ok (KB4 P7).
  - Saving takes effect at once in every open window, no restart.
- P2 One rule chooses the palette, in stfu-ui-keys, for both programs:
  - Windows reports its high contrast on: the system high contrast palette of AC4 (always wins, X11);
  - else "Hoher Kontrast": the app's own high contrast palette (P4), on every system;
  - else "Dunkel": the dark palette; "Hell": the light palette;
  - else ("Wie das System"): dark while the system reports DARK, else light.
  It follows the setting and the system live (Palettes.install already switches every scene).
- P3 The dark palette (dark.css): Modena turned dark through its base colours (-fx-base, -fx-background,
  -fx-control-inner-background; Modena derives text and borders from them), a lighter focus ring and accent, and
  dark versions of the app's own colours: the queue states as dark tints, the script editor's highlighting for a
  dark background, the line numbers.
- P4 The app's own high contrast palette (high-contrast-own.css), black on white: Modena's base colours white, text
  and every border black, the focus ring black and thick, selection black with white text; the app's own colours
  without fills (as AC4's system high contrast palette).
- P5 Every palette passes AC4's checks: the audits of every view of both programs, the queue entry in every state
  and the script editor run in light, dark and the own high contrast palette (text 4.5:1, borders and focus 3:1);
  the system high contrast palette keeps AC4's rule check (it needs JavaFX's own sheet, which only Windows applies).
- P6 Where JavaFX reports no colour scheme, "Wie das System" is light (a known limit, written in AC6).
- P7 By hand (AC5's checklist): each of the four choices in both programs, and the switch while windows are open.

## Tests
- [x] 1 Core: UiSettings' appearance is "Wie das System" by default; SettingsService saves and loads it with the
       other UI settings; the UiSettingsRepository contract keeps it (SQLite and PostgreSQL, the new key).
- [x] 2 stfu-ok's settings: "Darstellung" shows the four choices in order (German and English), loads the stored one,
       saves the chosen one and reports the change at once (as "Kein Tray-Symbol sichtbar" does).
- [x] 3 The control program: ControlSettingsFile reads and writes the appearance (an old file without the key gives
       "Wie das System"); its settings show "Oberfläche" with "Sprache" and "Darstellung"; a saved change is reported
       at once.
- [x] 4 The palette rule (P2) for every combination of the four choices, Windows' high contrast on or off, and the
       system's scheme LIGHT, DARK or not reported.
- [x] 5 Live: a new choice, the system switching to dark, Windows' high contrast going on and off each switch the
       palette of every open window (with Palettes.install).
- [x] 6 The dark palette: every view of stfu-ok, the playlist service window and the control program, the queue
       entry in every state, the script editor's highlighting and line numbers: no LOW_CONTRAST and no
       LOW_UI_CONTRAST finding.
- [x] 7 The own high contrast palette: the same audits pass; its rules give the app's own colours no fill and set
       Modena's base colours black and white.
- [x] 8 Every palette names the same colours (no colour missing in one of them), and ColourLiteralsTest still passes.
- [x] 9 The new texts in German and English (I18nQualityTest).
- [x] 10 Done: full build green, architecture tests green, README and docs/analysis/16-accessibility.md updated,
        PLAN AC4b ticked, CI green. Full build: 2665 tests, 0 failures (8 Windows-only skipped). CI run 52190365773
        green on all four jobs. A deliberately bad field border in the dark palette was caught by the view audits
        (checked, then restored). Not checked by hand yet: the four choices on real systems (AC5).
