# AC7 The release notes as Markdown: test list (DEC Q397, owner 2026-12-31)

Today (read in the code): the notes are HTML. The installed ones come from the app's resources
(`ResourceReleaseNotes`, `release-notes/release-notes-<lang>.html`, none written yet), an offer's from the release
assets `release-notes-<lang>.html` (`GitHubReleaseSource`). `NotesView` shows them in a WebView in "Neue Funktionen"
(`ReleaseNotesDialogs`) and in "Update verfügbar" (`UpdateDialogs`). The core passes the text through unread
(`InstalledReleaseNotes`, `UpdatePort.releaseNotes`, `UpdateOffer.releaseNotes`). Windows' UI Automation cannot see
into the WebView (Q397).

## Proposals
- P1 Files: one Markdown file per language, `stfu-app/src/main/resources/release-notes/release-notes-<lang>.md`
  (`de`, and `en` once written, Q245). That is where the app's resources already live, so the build needs no change;
  the mock JAR has them too (it contains stfu-app). The owner writes them; AC7 writes none of the real notes.
- P2 Release assets: `release-notes-<lang>.md` instead of `.html`; `GitHubReleaseSource` looks for those names. No
  release with HTML notes was ever published, so nothing old is read.
- P3 The GitHub link (DEC Q397) points to the same file in the repository, as GitHub shows it:
  `https://github.com/<repository>/blob/<ref>/stfu-app/src/main/resources/release-notes/release-notes-<lang>.md`,
  `<repository>` from `stfu.updater.repository` (default `strohitv/stfu-ok`). `<ref>`:
  - an offer: the release's tag as GitHub lists it;
  - the installed version: `v<version>` (the README's tags have an optional "v"; stfu-ok's will have one);
  - a build whose version ends in `-SNAPSHOT` (every build before a release, the mock JAR too): `main`.
  `<lang>` is the language of the shown file (the UI language, else `de`, as today).
- P4 The core carries the link next to the text: a new `ReleaseNotes(text, page)` (plain types) instead of `String`
  in `InstalledReleaseNotes`, `UpdatePort.releaseNotes`, `releaseNotesAtStart` and `UpdateOffer.releaseNotes`;
  `Release.notes` gives each language's download location and page. The core stays free of Markdown: it only passes
  the text on.
- P5 What the Markdown becomes (commonmark-java, CommonMark without extensions, only in stfu-adapter-ui):
  - headings: level 1-3 in three sizes, bold; levels 4-6 like level 3;
  - paragraphs: one empty line between blocks; a soft line break becomes a space, a hard one a line break;
  - bold, italic, inline code (monospace); combined where they are nested;
  - lists: "• " for bullets, "1. " for ordered ones (from their start number); a nested list indented one level;
  - code blocks: monospace, their lines as written;
  - block quotes: indented;
  - a thematic break (`---`): an empty line;
  - links: only `http://`, `https://` and `mailto:` (as today); any other link is plain text;
  - images: their alt text; HTML inside the Markdown is left out;
  - tables are not CommonMark: they stay plain text, line by line.
- P6 The view: a read-only RichTextFX `StyleClassedTextArea` (as the script editor uses RichTextFX), wrapping lines,
  with its own scroll bar; text can be selected and copied (Ctrl+C). Styles in `release-notes.css` with sizes in
  `em` (they follow the app's font size) and colours from the app's palettes (light, dark, high contrast, AC4).
- P7 Links: a styled range (class `link`, underlined); a click on it or Enter with the caret inside it opens it in
  the system browser. Elsewhere in the text Enter does what it does in the rest of the dialog (the default button,
  as DEC Q385 a). Over a link the pointer is a hand. While the area has the focus the caret shows, so a keyboard user
  sees where Enter acts. Tab and Shift+Tab leave the area (no keyboard trap, WCAG 2.1.2).
- P8 Button "Im Browser öffnen" / "Open in browser" in both windows, left of "Schließen" / "Später", which opens the
  shown notes' page (P3) in the system browser. Its accessibleHelp: "Zeigt die Versionshinweise auf GitHub, auch für
  Screenreader lesbar" / "Shows the release notes on GitHub, readable by screen readers too". Without notes ("Keine
  Versionshinweise vorhanden.", an offer without notes) the button is hidden. "Neue Funktionen" still opens on
  "Schließen" (DEC Q396 a); Shift+Tab reaches the button first. The texts are yours to review.
- P9 The mock (stfu-ok-mock): for the Windows check it shows sample notes with every element of P5
  (`stfu-ok-mock/src/main/resources/mock-release-notes/release-notes-de.md` and `-en.md`, read by the mock's own
  `ResourceReleaseNotes`), and its button opens them on `main` (P3). Never part of a release.
- P10 The WebView goes: `NotesView`'s WebView, `javafx-web` in both poms (about 70 MB less in the packaged builds,
  DEC Q224 overridden). Nothing else uses it.
- P11 Docs: README (Updater, release notes, new dependency commonmark-java, javafx-web gone), the CS7b checklist's
  item left out for Q397 back in: "W12: the notes look right, links open by click and Enter, 'Im Browser öffnen'
  shows them on GitHub and the screen reader reads them there".

## Tests
Core, stfu-testkit `UpdateServiceTest` (fakes):
1. `releaseNotes` gives the installed notes' text and page as the fake `InstalledReleaseNotes` has them.
2. `releaseNotesAtStart` gives them under the same rules as today (setting on, or once after an update).
3. An offer's notes: each language's fetched text with that language's page; notes that cannot be fetched are
   left out and logged, as today.

Updater adapter, stfu-adapter-updater:
4. `ResourceReleaseNotesTest`: reads `release-notes-<lang>.md` of the UI language, else `de`; null without a file.
5. Its page is the file's GitHub page at `v<version>` (P3), for the file read (an English UI without English notes:
   the `de` page).
6. A `-SNAPSHOT` version's page is at `main`.
7. `GitHubReleaseSourceIT`: the assets `release-notes-<lang>.md` are found (`.html` ones no longer); each language
   gets its download location and its page at the release's tag.

Markdown, stfu-adapter-ui `MarkdownNotesTest` (no JavaFX: text, style ranges and links):
8. Headings 1-3 get their text and classes `h1`-`h3`; levels 4-6 class `h3`; one empty line between blocks.
9. A paragraph: a soft line break becomes a space, a hard one a line break.
10. Bold, italic and inline code get `strong`, `em`, `code`; nested ones get both classes.
11. A bullet list gets "• ", an ordered one its numbers from its start; a nested list is indented one level.
12. A code block keeps its lines, class `code-block`; a block quote is indented, class `quote`.
13. A thematic break is an empty line.
14. An `http://`, `https://` or `mailto:` link is a range with its URL and class `link`; any other link is plain
    text.
15. An image gives its alt text; HTML is left out; a table stays plain text.

View, stfu-adapter-ui `NotesAreaTest` (headless JavaFX, fake browser):
16. The area shows the converted text with its style classes; it is read-only (typing changes nothing).
17. A click on a link opens its URL in the browser; a click beside a link opens nothing.
18. Enter with the caret inside a link opens it and goes no further; Enter elsewhere reaches the dialog's default
    button (`KeyProbe`, the whole keystroke).
19. The pointer is a hand over a link and the text pointer elsewhere.
20. Tab moves the focus out of the area to the next control, Shift+Tab to the one before.
21. Ctrl+C copies the selected text.

Windows, stfu-adapter-ui `ReleaseNotesDialogsTest`, `UpdateDialogsTest`:
22. "Neue Funktionen": "Im Browser öffnen" opens the notes' page; without notes it is hidden.
23. "Neue Funktionen" opens on "Schließen"; Shift+Tab from it lands on "Im Browser öffnen".
24. "Update verfügbar": the offer's notes in the area; "Im Browser öffnen" opens the offer's page for the shown
    language; an offer without notes hides it.
25. The accessibility audit finds nothing in both windows with notes using every element of P5, in the light, dark
    and high-contrast palettes (names, contrast of every text class and of links, target sizes).

Mock and Windows CI:
26. `MockReleaseNotesTest` (stfu-ok-mock): "Neue Funktionen" in the mock shows the sample notes and the page at
    `main`.
27. `MockWindowsSmokeIT` (Windows CI runner): in "Neue Funktionen", after Shift+Tab from "Schließen", UI Automation's
    focused control is the button named "Im Browser öffnen".

Kept green: `I18nQualityTest` (the new keys in German and English), `ViewsInPseudoLocaleTest`, the architecture
tests (commonmark and RichTextFX only in the UI adapter). Build changes without a test: commonmark-java added
(only stfu-adapter-ui), javafx-web removed.

## Done (2026-12-31): deviations and findings
- Test 26 is `MockReleaseNotesIT`, not `MockReleaseNotesTest`: it starts the mock's Spring context, as the module's
  other context tests (failsafe). It expects the file of the app's language (English on an English system).
- Test 25 also checks that the area is painted like a text field of the same palette (P6): without it the dark
  palette showed a white area with black text, which passed the contrast. The own high contrast palette paints no
  fills (`PalettesTest`), so its notes background is transparent on its white window.
- RichTextFX consumes Enter and Tab even when read-only: `NotesArea` lets both through with its input map (tests 18,
  20), except Enter inside a link.
- Tests 13, 21 and 23 passed at once (the separators already gave the break its line, RichTextFX copies, the button
  order did it): test-only commits.
- `NotesViewTest` (the WebView's link) is gone with the WebView; the links are tests 14, 17 and 18.
- Test 27 runs only on the Windows CI runner (step "windows smoke"); not run on this Linux machine.
