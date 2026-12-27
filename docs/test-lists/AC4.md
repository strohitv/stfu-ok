# AC4 Seeing: test list (owner: accepted 2026-12-27, P3 changed; DEC X10, Q351 a, Q352 a, X11)

## Facts checked for this list (JavaFX 27.0.1.1, 2026-12-27)
- The app's own colours: upload-item.css (6 state backgrounds), script-editor.css (4 highlight colours), one
  border in start-time-settings.fxml; the rest is JavaFX's Modena style. The control program has no stylesheet.
- Audit after AC3: 16 LOW_CONTRAST (the script editor's line numbers, 4.2:1), 3 SMALL_TARGET (the "-" buttons of
  add-videos and templates, 22 x 23).
- Modena's field borders (about 1.6:1 against white) and its focus colour #039ED3 (about 2.8:1 against #f4f4f4) are
  under the 3:1 of WCAG 1.4.11.
- High contrast: on Windows JavaFX itself switches Modena to its high contrast sheets (blackOnWhite, whiteOnBlack,
  yellowOnBlack) when the system's high contrast is on, and reports it (Platform.getPreferences(),
  "Windows.SPI.HighContrast"). macOS reports no "increase contrast" to JavaFX; Linux reports only the GTK theme name.
- A JavaFX tooltip hides after 5 seconds and when the pointer leaves its control (it cannot be pointed at).
- A ScrollPane does not scroll a control into view when it gets the focus.

## Proposals
- P1 Palettes: the colours of both programs live in shared palette stylesheets in stfu-ui-keys (light, high
  contrast), put on every window's scene of both programs (through javafx.stage.Window.getWindows(), so dialogs and
  alerts get them too). The app's own colours become named colours (for example -stfu-state-running); the Modena
  colours that fail are set in the light palette (field and box borders, focus colour). AC4b adds the dark one.
- P2 Contrast (WCAG 1.4.3, 1.4.11): text at least 4.5:1 (the line numbers get a darker colour), the borders of
  fields, combo boxes, check boxes and radio buttons and the focus ring at least 3:1 against their background, the
  queue states' text at least 4.5:1 on their background. The audit gets a check for borders and the focus ring
  (LOW_UI_CONTRAST), and a test runs every view in every palette.
- P3 High contrast (Q352 a): on Windows the app follows the system live: JavaFX's own high contrast sheet plus the
  app's high contrast palette, which leaves Modena's colours alone and shows the app's own ones without fills (a
  queue state as a border and its text; the script editor's highlighting as bold and italic in the text colour).
  macOS and Linux do not report it. Owner 2026-12-27: high contrast can always be chosen, on every system, Windows
  included: AC4b adds "Hoher Kontrast" as a fourth choice of "Darstellung" (black on white, the app's own palette);
  AC4 makes the high contrast palette and its automatic use on Windows.
- P4 200 % (WCAG 1.4.4, 1.4.10, Q351 a): every view is laid out at 640 x 512 (a 1280 x 1024 screen at 200 %); no text
  is cut ("..."), and a view that does not fit scrolls (ScrollPane) instead of cutting. The audit gets CUT_TEXT; the
  views it finds are fixed.
- P5 Focus (WCAG 2.4.7, 2.4.11): the focus ring is visible in every palette (P2), and a control that gets the focus
  inside a ScrollPane is scrolled into view (a helper applied with AccessibleViews.prepare).
- P6 Tooltips (WCAG 1.4.13): a tooltip stays while the pointer is on its control (no 5 s limit), waits a moment
  before hiding so the pointer can move onto it, and Esc closes it; that first Esc does nothing else. Set for every
  tooltip by AccessibleViews.prepare, the Esc by WindowKeys.
- P7 Target size (WCAG 2.5.8): every button at least 24 x 24 at 100 % (the three "-" buttons, and a minimum for all
  symbol buttons in the stylesheet).
- P8 Colour alone (WCAG 1.4.1): a queue entry's state is also its status text (already so), errors are text (already
  so); no other colour carries meaning (checked in the stylesheets above).
- P9 By hand: Windows high contrast on, both programs readable; a 200 % system scaling on Windows and Linux (AC5's
  checklist, DEC Q350 a).

## Tests
- [x] 1 The palette is on every window's scene of a program, also one opened later (an alert); it is put on once.
- [x] 2 The app's own colours come from the palette (upload-item.css, script-editor.css, the start time border use
       named colours only); a test finds no colour literal outside the palette files.
- [x] 3 The audit finds a field border and a focus ring under 3:1 (LOW_UI_CONTRAST) and a cut text (CUT_TEXT), on a
       sample view; and nothing on the same controls done right.
- [x] 4 Every view of stfu-ok, the playlist service window and the control program, in the light palette: no
       LOW_CONTRAST, no LOW_UI_CONTRAST, no SMALL_TARGET finding.
- [x] 5 The queue entry in every state, in the light palette: its texts at least 4.5:1 on the state's background.
- [x] 6 High contrast: with the system's high contrast reported on (a fake of the preferences), the high contrast
       palette is used, and the light one again when it goes off, live; without the key (macOS, Linux) the light one.
- [x] 7 The high contrast palette sets none of Modena's colours and gives the queue states and the highlighting no
       fill colour (a check over its rules).
- [x] 8 Every view at 640 x 512: no CUT_TEXT finding; the views that do not fit are inside a ScrollPane.
- [x] 9 A control that gets the focus inside a ScrollPane is scrolled into view, also inside a tab.
- [x] 10 A tooltip: no hiding after 5 s, a hide delay, Esc closes the shown tooltip and is used up; with no tooltip
        shown, Esc does what it did (WindowKeysTest).
- [x] 11 Every button is at least 24 x 24 (no SMALL_TARGET, test 4).
- [x] 12 Each queue state has its own status text (P8).
- [x] 13 Done: full build green, architecture tests green, README and docs/analysis/16-accessibility.md updated
        (limits: high contrast only on Windows), PLAN AC4 ticked, CI green.
        Full build: 2652 tests, 0 failures (8 Windows-only skipped). CI run 52185122938 green on Windows and both
        Ubuntu jobs; macOS got no runner (no step ran), accepted by the rule of 2026-12-27 (nothing macOS-specific;
        green on macOS in runs 52181685153 and 52182838213). CI's Ubuntu fonts cut texts that this machine's did not:
        the 200 % test now also runs in DejaVu Sans, the main and update views lost their fixed widths, the tasks'
        "Versuche" column got wider, and the audit judges only shown texts.
