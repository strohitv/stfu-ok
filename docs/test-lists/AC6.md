# AC6 Accessibility documents: outline (owner: accepted 2026-12-28; DEC X10, Q347-Q355, X11; prepared 2026-12-28 with AC4b)

AC6 writes documents only; this is the list of what they say, for review instead of a test list. It starts once
AC4b is merged, so the setting "Darstellung" is described as built. What the owner's check by hand (AC5) finds is
added later (PLAN AC5).

## Proposals
- P1 Two texts:
  - a user section "Barrierefreiheit / Accessibility" near the top of the README (short, in English like the
    README, for people deciding whether the app works for them), linking to
  - docs/accessibility-guide.md, a user guide in the style of docs/server-guide.md, which H1 takes into the user
    guide (docs/USER-GUIDE-FOR-AI.md). The developer notes of the README's "Accessibility (phase AC)" section stay
    where they are, as they are.
- P2 What the guide covers, each with what to do and the key or menu:
  - Keyboard only: every command has a key or a menu entry; F1 (Hilfe / Support > Tastenkürzel) shows them all;
    Esc and Enter everywhere; Strg+Bild ab/auf switches tabs; Alt opens the menus.
  - Screen readers: Windows (Narrator, NVDA) and macOS (VoiceOver) read every window, button, field and list
    entry (queue entries as "title, state", folders as their path); tooltips and the counts under fields are read
    as help; what to expect from desktop notifications.
  - Seeing: "Darstellung" (Wie das System / Hell / Dunkel / Hoher Kontrast) in Einstellungen > Oberfläche and in
    the control program's settings; Windows' high contrast is followed by itself; large text: the system's scaling
    up to 200 %, windows scroll instead of cutting; the focus ring; tooltips stay and close with Esc.
  - The control program and the playlist service window: the same as above.
- P3 Known limits, written plainly (docs/analysis/16-accessibility.md section 5):
  - Linux: no screen reader can read the app (JavaFX has no bridge to Orca, DEC Q348 a); the later console view
    is meant for that.
  - A screen reader is not told the window's language (Q354 a): set the reader's voice to the app's language.
  - Status changes are not announced (Q355 a): read the queue entry or the run controls; turn on desktop
    notifications in the template for the upload events.
  - High contrast follows the system only on Windows; elsewhere choose "Hoher Kontrast".
  - At 200 % the wide tool windows (templates, the playlist service window) scroll both ways.
- P4 The target the app is built against: WCAG 2.2 level AA for desktop software (EN 301 549 chapter 11), no
  formal conformance report (Q347 a); how to report a problem (the issue tracker, with the system, the screen
  reader and the window).
- P5 Languages: the guide in English, like docs/server-guide.md; the German UI texts in it as they appear
  ("Einstellungen > Oberfläche"), with their English UI text in brackets.

## Checks
- [x] 1 Every key, menu and setting the guide names exists as written (checked against shortcuts.txt, the bundles
       and the views; a link check of the README section). Deviation: the menu bar opens with F10 (the app's
       shortcut overview), not with Alt as P2 said; JavaFX 27 derives "Wie das System" on Linux from the theme's
       colours (checked in its classes), which the guide says.
- [x] 2 Every limit of docs/analysis/16-accessibility.md section 5 is in the guide.
- [x] 3 Done: README section and docs/accessibility-guide.md written, PLAN AC6 ticked (Markdown only: no CI run,
       merged at once).
