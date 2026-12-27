# Accessibility of version 1 (step AC1, DEC X10, Q347-Q352)

The requirements of phase AC. Answered by the owner 2026-12-26: Q347-Q352 all (a). The steps are planned in
docs/PLAN.md (AC2-AC6).

## 1 Goal
Version 1 is usable by people who use the keyboard only, a screen reader, a magnifier or large text, or who see
colours badly (DEC X10). UI changes of later phases follow the rules of this document.

## 2 Where the app stands (read in the code, 2026-12-26)
- Keyboard: done in phase KB. Every command has a key or a menu entry, Esc and Enter behave the same everywhere, the
  overview "Tastenkürzel" (F1) lists them (docs/analysis/12-shortcuts.md).
- Names for screen readers: no view sets `accessibleText`, `accessibleHelp` or `accessibleRole` (0 uses in the views
  and controllers). Buttons that show only a symbol are read as that symbol: "+", "↑", "↓", "-", "x" (Videos
  hinzufügen, Pfade, Templates, run controls), "⁂" (Duplizieren), "..." and "[...]" (choosers). Some have a tooltip,
  which a screen reader does not always read.
- Colour: a queue entry's state is also its background colour (upload-item.css: running blue, done green, error red);
  the state is written in its status text too, so colour is not the only sign. Contrast of the app's own colours
  (stfu.css, upload-item.css) is not measured yet.
- Text size: the app follows the system scaling (FxScale for JavaFX in the Swing host); it has no text size of its own.
- Hosts: the main window is a Swing JFrame with one JFXPanel (fixed decision in CLAUDE.md); all other windows are
  JavaFX Stages. The control program is a JFrame with a JFXPanel too.
- To verify in AC2, not yet checked: whether a screen reader reaches JavaFX content inside a JFXPanel (the main window)
  as it reaches a JavaFX Stage. JavaFX supports screen readers on Windows (UI Automation) and macOS (VoiceOver); on
  Linux it has no bridge to Orca as far as its documentation says, which AC2 confirms with the JavaFX version in use.

## 2a Facts checked in AC2 (2026-12-26)
- Linux: JavaFX has no bridge to the Linux accessibility interface (ATK / AT-SPI), so Orca cannot read JavaFX
  windows. The OpenJFX lead said in 2018 that it is not planned
  (https://mail.openjdk.org/pipermail/openjfx-dev/2018-October/022771.html); projects in 2026 still describe the same
  limit (https://github.com/Enadeag/car-charge-planner/issues/132). Known limit, DEC Q348 a.
- The main window (a JFXPanel in a Swing JFrame) is most likely not readable by screen readers on any system:
  - In the JavaFX 27.0.1.1 classes in use, accessibility reaches a screen reader through `com.sun.glass.ui.Accessible`,
    which `GlassViewEventHandler` hands out for a native JavaFX window; the embedded scene of a JFXPanel
    (`EmbeddedScene`) has no such handler, and `JFXPanel` has no `AccessibleContext` of its own for Swing's bridge
    (checked by searching the class files for "accessib").
  - A report with this symptom: a screen reader reads the frame's title but not the JavaFX content in a JFrame, the
    Java Access Bridge did not help (https://community.oracle.com/thread/4206358). No OpenJDK bug or fix for it was found
    (https://wiki.openjdk.org/display/OpenJFX/Accessibility+Exploration).
  - Not run with a screen reader (Opus cannot, DEC Q350 a). The control program is a JFXPanel in a JFrame as well.
  - Every other window of stfu-ok is a JavaFX Stage and reaches screen readers on Windows (UI Automation) and macOS.
  - Following Q349 a, the owner decides with these facts: Q353.
  - The owner's Narrator check (Windows 11, 2026-12-27) confirmed it: the settings window (a Stage) is read; in the
    main window Tab moves the focus without any announcement, only clicked buttons are read. DEC Q353 b: both windows
    become JavaFX Stages, the Windows taskbar progress moves with them (AC2b, AC2c).
- The automated audit (AccessibilityAudit, AccessibilityReportTest): 124 findings in the 21 views of stfu-ok, listed
  in docs/analysis/16b-accessibility-audit.md: 32 controls without a spoken name (the symbol buttons and images), 73
  fields without a label tied to them, 16 texts under 4.5:1 (the script editor's line numbers), 3 buttons too small.
  Not audited yet: the playlist service window and the control program (other modules), and the entries that only
  appear with data (queue entries, tables); AC3 and AC4 add them.

## 2b Done in AC3 (2026-12-27)
- Names, labels, help (WCAG 1.1.1, 1.3.1, 2.4.6, 4.1.2): every view of stfu-ok, of the playlist service window and of
  the control program has no control without a spoken name, no field without a label and no tooltip that is not
  also the control's help; tests over every view keep it so (AccessibilityReportTest, WindowAccessibilityTest, the
  control program's view tests). Symbol buttons are named from the bundles (`a11y.*`), a label names its field with
  `<properties labelFor="id"/>` (AccessibleViews), a tooltip is the control's help (AccessibleHelp), a count or an
  error under a field is that field's help while it shows. Queue entries are read as "<title>, <state>", their
  thumbnail as "Vorschaubild: <title>", a watched folder as its path.
- Sensory words (WCAG 1.3.3): SensoryWordsTest scans every bundle; the only hits are a list's order ("nach oben
  schieben") and English "left"/"right" meaning "remaining"/"correct".
- Errors (WCAG 3.3.1-3.3.3): the 111 error texts of all bundles (keys with error, invalid, fail, missing, not found,
  unreachable, refused) were read. Each names the field or thing and says what is wrong. Five did not say what to do
  although it is clear, and now do: error.categoriesNotLoaded, error.languagesNotLoaded, error.updateDownloadFailed
  ("Bitte später erneut versuchen."), error.signInFailed ("Bitte erneut anmelden."), queue.error.THUMBNAIL_REJECTED
  (what YouTube accepts, as the mail says). error.invalidPage is never shown to users (a paging guard of the core).
  Errors about the queue, the settings and the paths are shown in dialogs, which screen readers read; errors next to
  a field are its help (above).
- Language (WCAG 3.1.1) and announcements (WCAG 4.1.3): known limits of JavaFX 27, DEC Q354 a, Q355 a (section 5).

## 2c Done in AC4 (2026-12-27)
- Palettes (P1): every colour of both programs is named in the shared palettes of stfu-ui-keys (ui/palette/light.css,
  high-contrast.css), put on every window's scene (Palettes.install, also dialogs and alerts); ColourLiteralsTest keeps
  colour values out of every other stylesheet and view.
- Contrast (1.4.3, 1.4.11): the light palette sets Modena's field and box borders (#858585) and the focus ring (#0b6aa2,
  5.3:1) and darker line numbers (6.2:1); the audit checks text (4.5:1), field borders, boxes and the focused control's
  ring (3:1) over every view of both programs, and the queue entry's texts on every state colour.
- Size (2.5.8): every button at least 24 pixels wide (stfu.css); no button under 24 x 22.
- 200 % (1.4.4, 1.4.10, Q351 a): every window's content is in a ScrollPane (Reflow): it fills the window while there is
  room and scrolls instead of cutting when there is not; every view at 640 x 512 (a 1280 x 1024 screen at 200 %)
  shows its texts in full. The scrolling can go both ways in the wide tool windows (templates, the playlist service
  window), which WCAG 1.4.10 allows for content that needs a two-dimensional layout.
- Focus (2.4.7, 2.4.11): the ring reaches 3:1; a focused control out of sight is scrolled into view (FocusInView).
- Tooltips (1.4.13): they stay while pointed at, wait 1.5 s before hiding, and Esc closes them first.
- Colour alone (1.4.1): every coloured queue state also has its own status text.
- High contrast (Q352 a): on Windows the app follows the system's high contrast live (JavaFX's own high contrast sheet
  for Modena, the app's high contrast palette for its own colours, without fills). macOS and Linux do not report it to
  JavaFX; there, and on Windows too, AC4b's "Darstellung" offers "Hoher Kontrast" (DEC X11).

## 2d Done in AC4b (2026-12-28)
- "Darstellung" (DEC X11) in stfu-ok's Einstellungen > Oberfläche and in the control program's settings (group
  "Oberfläche"): "Wie das System" (default), "Hell", "Dunkel", "Hoher Kontrast"; stored as "ui.appearance" (stfu-ok's
  app_setting table, the control program's control.properties); a saved choice switches every open window at once.
- One rule (Palettes.forChoice) picks the palette: Windows' high contrast always wins; else "Hoher Kontrast" is the
  app's own black on white palette (high-contrast-own.css, on every system), "Dunkel" the dark one (dark.css), "Hell"
  the light one, and "Wie das System" dark while JavaFX reports the system dark (Platform.getPreferences()), else
  light; it follows the setting and the system live.
- Every palette names the same colours; every view of both programs, the queue entry in every state and the script
  editor pass the contrast checks in light, dark and the own high contrast palette.

## 3 The target (Q347 a)
WCAG 2.2 level AA, applied to desktop software the way EN 301 549 chapter 11 does, is the checklist. There is no formal
conformance report. Where a criterion speaks of "web pages", it means "windows" here.

## 4 Requirements
Each line: the WCAG criterion, what it means for stfu-ok and the control program, and the step that does it.

| WCAG 2.2 | Requirement | Step |
|---|---|---|
| 1.1.1 Non-text content | every button, image and icon has a spoken name: the symbol buttons ("+", "↑", "x", "⁂", "..."), the thumbnails ("Vorschaubild von ..."), the tray icon's tooltip | AC3 |
| 1.3.1 Info and relationships | every field is tied to its label (`Label.labelFor`), groups have their title as name, tables their column titles | AC3 |
| 1.3.3 Sensory characteristics | no text refers to a place or colour only ("the red one", "the button on the right") | AC3 |
| 1.4.1 Use of colour | a state is never shown by colour alone: the queue entry's state also as text (already so), errors also as text | AC4 |
| 1.4.3 Contrast (minimum) | text at least 4.5:1 against its background, large text 3:1, for every colour in the app's stylesheets | AC4 |
| 1.4.4 Resize text | every window works at 200 % system scaling: no cut-off texts, scrolling where it does not fit (Q351 a) | AC4 |
| 1.4.10 Reflow | at 200 % a window fits a 1280 x 1024 screen, with scrolling inside where needed | AC4 |
| 1.4.11 Non-text contrast | controls, their borders and the focus at least 3:1 | AC4 |
| 1.4.13 Content on hover or focus | tooltips stay while pointed at and close with Esc | AC4 |
| 2.1.1, 2.1.2 Keyboard, no trap | done in phase KB; AC5 checks it by hand | KB, AC5 |
| 2.1.4 Character key shortcuts | done: no single-letter keys (DEC Q260 c) | KB |
| 2.2.1 Timing adjustable | the waiting shutdown can be cancelled (Esc, "Herunterfahren abbrechen"); no other time limit | done |
| 2.4.3 Focus order | Tab follows the reading order in every window | AC5 |
| 2.4.6 Headings and labels | group titles and labels say what a field is | AC3 |
| 2.4.7, 2.4.11 Focus visible, not obscured | the focus is always visible and never hidden behind another part | AC4 |
| 2.5.8 Target size (minimum) | buttons at least 24 x 24 pixels (at 100 %) | AC4 |
| 3.1.1 Language | the windows report their language (German or English) to the screen reader; JavaFX cannot, a known limit (Q354 a) | AC3 |
| 3.2.1, 3.2.2 On focus, on input | moving the focus or choosing a value never starts something by itself (a combo box does not save, a tab does not upload) | AC5 |
| 3.3.1-3.3.3 Errors | an error names the field and says what is wrong and how to fix it (most already do, DEC P2) | AC3 |
| 4.1.2 Name, role, value | every control has name, role and value for the screen reader (JavaFX's own roles, `accessibleText` where its text is not enough) | AC3 |
| 4.1.3 Status messages | changes the user did not focus are announced: the queue entry's progress at a step change, the run state, a finished upload; JavaFX cannot announce, a known limit (Q355 a): the status texts are named and readable where they are, the upload events come as desktop notifications where turned on | AC3 |

High contrast (Q352 a): a high contrast style of the app's own colours, used while the system's high contrast setting
is on (where JavaFX reports it; AC4 checks Windows and macOS).

Light and dark mode (DEC X11, owner 2026-12-27): AC4 puts every colour into a palette; AC4b adds a dark palette and
the setting "Darstellung" ("Wie das System", "Hell", "Dunkel") in both programs. Every palette passes the contrast
rules above; the system's high contrast setting always wins.

## 5 Limits
- Linux has no screen reader bridge in JavaFX (Q348 a): a known limit, written in the README and the user guide; the
  later console view (CLI phase) serves screen reader users there.
- The main window was a JFXPanel in a Swing window, which screen readers do not reach (AC2, the owner's Narrator
  check); it becomes a JavaFX Stage, like the control program's window (DEC Q353 b, AC2b, AC2c).
- The language of a window (WCAG 3.1.1, Q354 a): JavaFX 27 does not tell a screen reader the window's language (no
  UI Automation culture on Windows, no attribute on macOS); the reader speaks with its own voice setting. The app's
  language follows the system's by default, so both match unless the user switches the app's language.
- Announcements (WCAG 4.1.3, Q355 a): JavaFX 27 raises no live region or notification event (Windows) and no
  announcement (macOS), so a change the user did not focus is not spoken. The status texts (queue entry, run controls)
  are named and can be read where they are; the upload events (video found, upload started, finished, failed) come
  as desktop notifications where the template turns them on.
- "Wie das System" is light where JavaFX reports no dark scheme (AC4b P6).
- High contrast follows the system only on Windows (AC4): macOS and Linux do not report it to JavaFX 27; the choice
  "Hoher Kontrast" (AC4b) serves them.
- Opus cannot run a screen reader (Q350 a): AC5's checklist is run by the owner, on Windows (NVDA or Narrator) and
  macOS (VoiceOver); the findings get tests and fixes.

## 6 The steps of phase AC
- AC2 Facts: JFXPanel and Linux checked with sources (Q348, Q349); an automated check that lists every control
  without a spoken name, every colour pair under its contrast, every button under 24 x 24.
- AC3 Names and announcements: 1.1.1, 1.3.1, 1.3.3, 2.4.6, 3.1.1, 3.3.x, 4.1.2, 4.1.3; a test over every view keeps
  every control named.
- AC4 Seeing: 1.4.x, 2.4.7, 2.4.11, 2.5.8 and the high contrast style; tests compute contrast and sizes.
- AC5 By hand: the checklist per window for the owner, the findings fixed with tests.
- AC6 Documents: the accessibility section of the README and of the user guide (H1), with the limits of section 5.
