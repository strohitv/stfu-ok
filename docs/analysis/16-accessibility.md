# Accessibility of version 1 (step AC1, DEC X10): draft for the owner

Status: draft. The questions Q347-Q352 decide the target; after the answers AC1 writes the final requirements here and
plans the steps of phase AC in docs/PLAN.md.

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

## 3 Proposed steps of phase AC (after the answers)
- AC2 Facts: the screen reader questions of section 2 checked (JFXPanel, Linux) with sources, and an automated check
  that lists every control without a name a screen reader can read.
- AC3 Names: every control has a spoken name (`accessibleText` from the ResourceBundles, German and English), list and
  table entries speak their text, images their meaning; a test over every view keeps it so.
- AC4 Seeing: contrast of every own colour at least 4.5:1 for text (3:1 for large text and controls), checked by a test
  from the stylesheets; a visible focus everywhere; state never by colour alone; text size per Q351, high contrast
  per Q352.
- AC5 By hand: a checklist per window for the screen readers of Q350; the owner (or a helper) runs it, the findings get
  tests and fixes.
- AC6 Documents: an accessibility section in the README and later in the user guide (H1), with the known limits (for
  example Linux, Q348).

## 4 Questions
See docs/QUESTIONS.md, section "Open questions from AC1": Q347-Q352.
