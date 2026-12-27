# AC3 Spoken names and announcements: test list (owner: accepted; DEC X10, Q347 a, Q354 a, Q355 a)

## Proposals
- P1 Scope: every window of stfu-ok (the 21 views of ui/*.fxml), the playlist service window with its sign-in and
  task dialog (stfu-ok-playlistservice-window), the control program's window and settings; and the parts that only
  appear with data: the queue entry (upload-item), the watched folder entry (watch-path-item), the components
  (video-details-editor, date-time-field, start-time-settings, notification-settings-editor, playlist-target-editor),
  table rows and list cells.
- P2 The audit of AC2 (AccessibilityAudit) moves to the shared test-jar of stfu-ui-keys, so both programs test with
  it, and becomes a guard: a test per program fails on any NO_NAME or NO_LABEL finding in any view (today 32 + 73
  in stfu-ok). LOW_CONTRAST and SMALL_TARGET stay reported for AC4; the report file stays.
- P3 Names (WCAG 1.1.1, 4.1.2): every button that shows only a symbol ("+", "-", "↑", "↓", "⁂", "...", "[...]",
  "+1", "-7" ...) gets a spoken name (accessibleText) from the bundle, German and English, saying what it does
  ("Videos hinzufügen", "Nach oben schieben", "Datei auswählen" ...); the symbol and the tooltip stay. A thumbnail is
  "Vorschaubild: <title of the video>"; an image that only decorates is marked so (a property the audit skips).
- P4 Labels (WCAG 1.3.1, 2.4.6): every field is tied to its visible label (`labelFor` in the FXML); a field without a
  visible label (for example a search field or a cell editor) gets a name from the bundle. A group's title stays its
  visible title (TitledPane); table columns are read with their titles (JavaFX does that).
- P5 Help: a control's tooltip also becomes its accessibleHelp (one helper applied when a view is loaded, in both
  programs), so a screen reader can read the explanation that a mouse user sees.
- P6 Sensory words (WCAG 1.3.3): a test scans both programs' bundles (German and English) for place and colour words
  (rechts, links, rot, grün, gelb, blau, oben, unten; right, left, red, green, yellow, blue, above, below); each hit
  is reworded or allowed in the test with its reason (for example list order: "Nach oben schieben").
- P7 Errors (WCAG 3.3.1-3.3.3): the error texts of both bundles are reviewed: each names the field or thing, says
  what is wrong and, where it can, how to fix it; the review is a list in docs/analysis/16-accessibility.md, and
  texts that fail are reworded. An error shown next to a field (for example too long tags in the video details)
  also becomes that field's accessibleHelp while it shows.
- P8 Custom components (WCAG 4.1.2): the queue entry is read with the video's title and its state ("Video X,
  Hochladen 40 %"), the watched folder entry with its path, the date/time field's parts as "Datum" and "Uhrzeit".
- P9 Language (WCAG 3.1.1): as Q354 decides (recommended (a): a known limit, written with the others).
- P10 Announcements (WCAG 4.1.3): as Q355 decides (recommended (a): a known limit; the status texts are named and can
  be read where they are; the upload events come as desktop notifications where turned on).
- P11 By hand: whether Narrator and VoiceOver read the names as intended is AC5's checklist (DEC Q350 a).

## Tests
- [x] 1 Refactoring: AccessibilityAudit and its tests move to stfu-ui-keys' test-jar; stfu-ok's report test uses it
       there and finds the same 124 findings.
- [x] 2 stfu-ok: every view of ui/*.fxml (German, 1024 x 720) has no NO_NAME and no NO_LABEL finding.
- [x] 3 The playlist service window, its sign-in pane and task dialog, the control program's window and its
       settings: no NO_NAME and no NO_LABEL finding (new audit runs in their modules).
- [x] 4 The parts with data (P1): a queue entry in each state, a watched folder entry, each component, a table with
       a row: no NO_NAME and no NO_LABEL finding. Done: the queue entry with data (UploadItemTest); the components in
       the views of test 2; the watched folder entry and the tables show text only (labels, text cells), which the
       audit has nothing to find in, and JavaFX reads a table's column titles itself.
- [x] 5 The symbol buttons' names (P3): each named as listed in the test, in German and in English.
- [x] 6 A thumbnail's name has the video's title; a decorative image is skipped by the audit and has no name.
- [x] 7 A tooltip becomes the control's accessibleHelp, also when the tooltip is set or changed later (P5).
- [x] 8 The sensory-word scan over all bundles passes (P6): no hit outside its allow list.
- [x] 9 Error texts (P7): the reviewed texts are reworded where needed (tests where they are shown); a field's error
       is its accessibleHelp while it shows and is gone when fixed.
- [x] 10 The queue entry's, the watched folder entry's and the date/time field's names (P8), also after a change of
        state or value.
- [x] 11 Q354 and Q355 as decided (with (a): the limits in docs/analysis/16-accessibility.md section 5 and the README).
- [x] 12 The English bundles have every new key (I18nQualityTest).
- [x] 13 Done: full build green, architecture tests green, README updated, PLAN AC3 ticked, CI green.
        Full build: 2635 tests, 0 failures (8 Windows-only skipped). CI run 52171896927 green on Windows and both
        Ubuntu jobs; macOS got no runner (no step ran), accepted by the rule of 2026-12-27 (nothing macOS-specific).
        Whether Narrator and VoiceOver read the names as intended is AC5's check by hand (P11).
