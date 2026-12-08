# 06 Template language, scripts, scheduling (step A6)

Source: legacy-csharp/ (read-only). Paths relative to it; Auto =
STFU.Lib.Youtube.Automation, Prog = Auto/Programming. The old app was not
run. The scheduling examples in section 2 come from a literal, throw-away
port of PublishTimeCalculator to Python (not committed), run against chosen
inputs; "(reading)" marks other conclusions drawn from code only.

## 1. Templates, placeholders, scripts

### 1.1 Template fields and where they are used

ITemplate / Auto/Templates/Template.cs. "Evaluated" = run through
ExpressionEvaluator.Evaluate (placeholders and code blocks).

| Field | Default | Used in | Evaluated |
|---|---|---|---|
| Id, Name | 0 is the undeletable default template | selection by path | no (Name becomes the `template` constant) |
| Title | "" | video title; `<` and `>` removed, cut to 100 chars | yes |
| Description | "" | video description; `<` `>` removed, cut to 5000 | yes |
| Tags | "" | split at "," after removing `<` `>` and cutting to 500 chars; parts are not trimmed | yes |
| ThumbnailPath | "" | thumbnail file (no `<` `>` removal, no cut) | yes |
| Category | 20 "Gaming" | video category | no |
| DefaultLanguage | "de" | video language | no |
| Privacy | private | video privacy, unless the start-times option "privat" | no |
| License | youtube | video license | no |
| IsEmbeddable / PublicStatsViewable | on / off | video status | no |
| NotifySubscribers / AutoLevels / Stabilize | on / off / off | insert parameters | no |
| ShouldPublishAt, PublishTimes, NextUploadSuggestion | off, empty, next full hour | scheduling (section 2) | no |
| AddToPlaylist, PlaylistId | off, none | playlist step | no |
| SendToPlaylistService, AccountId, PlaylistIdForService, PlaylistTitleForService | off, -1, "", "" | playlist service (design only in v1) | no |
| PlannedVideos | empty | placeholder values (1.4) | - |
| MailTo and 8 notification flags | finished and failed desktop on | notification settings copied into the job (A7) | no |
| EnableExpertMode | off | only shows the C# tabs in W6 | no |
| CSharpPreparationScript, CSharpCleanUpScript | German comment header only | scripts (1.5) | run as code |
| ReferencedAssembliesText | German comment header only | extra assemblies (1.6) | parsed per line |

Evaluation order per video (TemplateVideoCreator.CreateVideo, :71-104):
preparation script (in the evaluator constructor), Title, Description,
ThumbnailPath, Tags. All use ONE script state, so variables from the
preparation script or an earlier block are visible in later blocks and
fields. The same state is used for the cleanup script after the upload.

### 1.2 Placeholder syntax (Prog/ExpressionEvaluator.cs:282-421)

The text is scanned left to right for `<`:
- `<<<` (and at least one more character after it) starts a code block,
  which ends at the FIRST `>>>` after it (IndexOf, no nesting, no awareness
  of strings: a `>>>` inside the code ends the block). The code between is
  run (1.5) and the whole block is replaced by the result.
- any other `<` starts a simple placeholder that ends at the matching `>`
  (nested `<` `>` pairs are counted). The name between (trimmed,
  lowercased) is looked up in the planned video for this file (1.4);
  unknown names give "".
- an unclosed `<` or `<<<` stays as text.
- after a replacement the scan continues right after the START of the
  replaced region, so it also scans the inserted value: a value or script
  result containing `<x>` or `<<<...>>>` is evaluated again (reading). Code
  in planned-video values or file contents read by a script can be run this
  way.
- finally every remaining `<` and `>` is removed from the whole text (also
  in the thumbnail path). YouTube does not allow `<` `>` in titles and
  descriptions, which explains this.

Built-in constants are NOT available as simple placeholders: `<file>` looks
for a planned-video field "file" and normally gives "". Constants only exist
inside code blocks and scripts (ADD 1 says "<fieldname> ... of the planned
video or built-in field"; see SC9).

### 1.3 Constants (Prog/ExpressionEvaluator.cs:19-29, :124-131)

Defined as C# `const string <name> = @"<value>";` after the standard
functions, for the file F and the template name:

| Name | Value | Example for `C:\video\test.mp4` |
|---|---|---|
| file | full path | `C:\video\test.mp4` |
| filename | name without extension | `test` |
| fileext | extension WITH dot (FileInfo.Extension) | `.mp4` (the help text in W6 says "mp4": the help text is wrong) |
| filenameext | name with extension | `test.mp4` |
| folder | full directory path | `C:\video` |
| foldername | directory name | `video` |
| template | template name | `Let's Play` |

A value containing `"` (possible in template names) breaks the verbatim
string and fails compilation; that exception is not caught there, so the
evaluator cannot be created and the video is not created (reading).

### 1.4 Planned videos

- Per template: a list of entries (Name, Fields: name to value). Edited in
  W6 tab "Videos planen" (W7 adds a name).
- Match: an entry whose Name equals the file name without extension OR with
  extension, case-insensitive (first match wins). Field names are compared
  lowercased and trimmed.
- The editable fields are all simple placeholder names found in title,
  description, tags and thumbnail path (code blocks skipped). Opening the
  tab rebuilds every entry's fields to exactly these names: values of
  placeholders that are no longer used are deleted (TemplateForm.RefreshFieldNames).
- A field used only in the description gets a multi-line editor
  (IsFieldOnlyInDescription).
- Planned entries are never removed automatically after use.

### 1.5 Scripts and code blocks (Roslyn CSharpScript 1.3.2)

Construction of an evaluator (ExpressionEvaluator constructor, :42-149),
once per video:
1. load extra assemblies (1.6) into the script options;
2. run the standard functions (1.7) as the first script, then each constant;
3. run the preparation script with the assembly options.
Code blocks run with `ContinueWithAsync(code)` on the shared state; the
result is the value of the last expression (`ReturnValue?.ToString()`, ""
when null or a statement). The cleanup script runs after a successful
upload as a completion action, before the file move, synchronously.

The cleanup script and the state live only in memory: after an app restart
a resumed job has no evaluator and no cleanup action, so its cleanup script
never runs (reading; completion actions are not persisted).

### 1.6 Extra assemblies (ReferencedAssembliesText)

One entry per line; empty lines and lines starting with `//` are ignored
(no block comments). For each entry, in this order: Assembly.LoadFrom (a
DLL path, relative to the working directory, which the help text calls the
exe directory), Assembly.Load (assembly name), GAC lookup through fusion.dll
(Windows only). If all fail, three errors are logged and the entry is
skipped. Assemblies are loaded into the app's own domain and stay loaded.
The options are passed to the preparation and cleanup scripts; code blocks
continue the state without passing options (Roslyn then reuses the previous
options; not verified). New app: extra JARs (DEC QL2), loading and security
in A9.

### 1.7 Standard functions (Prog/StandardFunctions.cs)

First script of every evaluator; shown read-only in W6 "Systemfunktionen".
Usings: System, System.Collections.Generic, System.IO, System.Text,
System.Threading.

| Function | Behavior (exact) |
|---|---|
| `string ReadFile(string path)` | whole file as text (StreamReader default: UTF-8, BOM detection); "" if the file does not exist; other I/O errors throw |
| `string FindNumber(string input, int numberToFind = 1)` | splits the input into "numbers": runs of characters for which `char.IsDigit` is true (also non-ASCII digits), plus at most one decimal separator of the CURRENT culture (German: `,`) anywhere in the run, even at the start or end. Returns the n-th (1-based) run, "" if there are fewer. Examples with German culture: `"Folge 12"` gives `12`; `"Teil 3, Folge 4"` gives `3,` (the comma is taken), second gives `4`; `"Folge, 4"` gives `,` (a lone separator counts as a number); `"1,5 und 2"` gives `1,5`; `"-7"` gives `7` (no sign); `"Ep. 1.5"` gives `1` then `5`. |
| `string RemoveLeadingZeros(string input)` | removes leading `0` characters; `"007"` gives `7`, `"000"` gives `0`, `"0a"` gives `a`, `""` gives `""` |

The culture dependence of FindNumber and the separator quirks are legacy
behavior; SC10 asks whether to keep them.

### 1.8 Validation (W6 "Speichern")

ExpressionEvaluator.IsValid (:168-214) checks only the STRUCTURE of title,
description, tags and thumbnail path: every simple `<` has its matching `>`
and every `<<<` has a later `>>>`. It does not compile or run code. Invalid
fields are named in a message box ("Bitte überprüfe folgende Felder: ...")
and the template is not saved. Scripts (preparation, cleanup) and the
assembly list are not validated at all.

## 2. Publish scheduling

### 2.1 Data

- PublishTime (Auto/Templates/PublishTime.cs): DayOfWeek, Time (time of
  day), SkipDays (>= 0). The template keeps them as an ORDERED list; W6 can
  reorder it (↑ ↓). "Täglich" adds seven entries Monday to Sunday with the
  same time. "+1/-1/+7/-7" change SkipDays of the selected entries (not
  below 0).
- ShouldPublishAt: only selectable when the template privacy is "Privat";
  choosing another privacy unticks it (TemplateForm, :privacyComboBoxSelectedIndexChanged).
- NextUploadSuggestion: a local date-time per template. When never set, it is
  the next full hour at the moment it is first read. Editable in W6
  ("Veröffentlichungsdatum nächstes Video").
- A video gets a publishAt only if all hold (TemplateVideoCreator.cs:89-102):
  not "upload private" for this run, template privacy private,
  ShouldPublishAt, at least one publish time.

### 2.2 Algorithm (Auto/Internal/Templates/PublishTimeCalculator.cs)

One calculator per path configuration and run (AutoUploader start, or the
add-videos dialog). State: `last` (date-time), `pos` (index into the list),
`first` (true until the first calculation).

Constructor (start S, optional start index):
- with an index >= 0: pos = index (never used in practice, see A5 3.3);
- else, for each slot i in list order: candidate = S, plus one day if S's
  time of day is LATER than the slot time; then forward to the slot's
  weekday (0..6 days) at the slot time. pos = the slot with the EARLIEST
  candidate; ties go to the earlier list index. A slot at exactly S's time
  on S's weekday counts for today.
- last = S.

Next publish time (non-preview and preview):
1. Repeat while the result is before NOW (wall clock):
   a. slot = list[pos]; days = weekday distance from `last` to slot
      (0..6); if days is 0 and the slot time is before (first calculation)
      or not after (later calculations) the time of `last`, days = 7.
      (The check reads the STORED pos and last, not the loop's current
      values; see 2.4.)
   b. result = date(last + days) at slot time.
   c. last = result + slot.SkipDays days.
   d. pos = the next index in LIST order (cyclic) whose next occurrence
      after the result lies strictly after `last`.
2. Non-preview stores last and pos; preview only returns the result (but
   it does clear `first`).

So the list is a cycle: each video takes the next entry in list order, at
its next occurrence after the previous video's time plus that entry's skip
days. A start date in the past is moved forward slot by slot until the
result is in the future.

### 2.3 Worked examples

Computed with the literal port; NOW = Monday 2026-12-07 10:00 unless noted.
"Suggestion" = the preview after the video, i.e. the value saved as
NextUploadSuggestion.

| # | Publish times (list order) | Start | Videos (publishAt) | Suggestion after the last one |
|---|---|---|---|---|
| A | Mo 18:00, Mi 18:00, Fr 18:00 | Mo 07.12 10:00 | Mo 07.12 18:00, Mi 09.12 18:00, Fr 11.12 18:00, Mo 14.12 18:00 | Mi 16.12 18:00 |
| B | same | Mo 07.12 18:00 (exactly the slot) | Mo 07.12 18:00, Mi 09.12 18:00 | Fr 11.12 18:00 |
| C | same | Mo 07.12 19:00 | Mi 09.12 18:00, Fr 11.12 18:00 | Mo 14.12 18:00 |
| D | daily 18:00, Monday with skip 1 | Mo 07.12 10:00 | Mo 07.12 18:00, Mi 09.12 18:00 (Tuesday skipped), Do 10.12 18:00 | Fr 11.12 18:00 |
| E | Mo, Mi, Fr 18:00 | Mo 30.11 18:00 (one week old) | Mo 07.12 18:00, Mi 09.12 18:00 | Fr 11.12 18:00 |
| F | Mo, Mi, Fr 18:00, start index 2 | Mo 07.12 10:00 | Fr 11.12 18:00, Mo 14.12 18:00 | Mi 16.12 18:00 |
| G | Sa 12:00 skip 6 | Mo 07.12 10:00 | Sa 12.12, Sa 19.12, Sa 26.12 (weekly: skip 6 does not skip a week) | Sa 02.01 |
| K | Sa 12:00 skip 7 | Mo 07.12 10:00 | Sa 12.12, Sa 26.12, Sa 09.01 (every second week) | Sa 23.01 |
| H | Fr 18:00, Mo 18:00 (unsorted) | Mo 07.12 10:00 | Mo 07.12, Fr 11.12, Mo 14.12 (all 18:00) | Fr 18.12 18:00 |
| I | Mo 10:00, Mo 18:00 | Mo 07.12 08:00, NOW 08:00 | Mo 07.12 10:00, Mo 07.12 18:00, Mo 14.12 10:00, Mo 14.12 18:00 | Mo 21.12 10:00 |
| M | daily 10:00 then daily 18:00 (14 entries, "Täglich" twice) | Mo 07.12 08:00, NOW 08:00 | Mo 07.12 10:00, Di 08.12 10:00, Mi 09.12 10:00, Do 10.12 10:00 | Fr 11.12 10:00 |
| J | Mo 10:00, Mo 18:00 | Mo 30.11 08:00 (in the past), NOW Mo 07.12 08:00 | does not terminate | - |

Notes on the examples:
- F needs a start index, which the UI never passes (A5 3.3, SC8 decided to
  make it work).
- M: the order is the list order, not the time order: a week of 10:00
  slots, then a week of 18:00 slots, not two videos per day.
- J: see 2.4, R-S1.

### 2.4 Problems found (reading and simulation)

| # | Problem |
|---|---|
| R-S1 | Endless loop: with two entries on the same weekday and a start date in the past, step 1a compares against the stored pos/last instead of the loop values; the result jumps back and forth between the two times of the old day and never reaches NOW (example J). The caller (watcher thread or the add-videos worker) hangs. |
| R-S2 | Times are naive local wall-clock times (DateTime without zone); publishAt is sent with the local offset at send time. Nonexistent or doubled local times on daylight-saving days are not handled. ADD 2 requires an explicit time zone and DST tests. |
| R-S3 | NOW is the real clock (DateTime.Now) inside the calculator; ADD 2 requires an injected clock. |
| R-S4 | `first` is also cleared by a preview, so a preview between real calculations changes the same-day rule from "before" to "not after" (it always happens: every video computes a preview right after). |
| R-S5 | "Eigener Starttag" never reaches the calculator (A5 3.3). |

### 2.5 Next upload suggestion: when it advances

| Path | When the suggestion is saved |
|---|---|
| AutoUploader (watcher or scan) | immediately when the video is CREATED (queued): `template.NextUploadSuggestion = preview` (TemplateVideoCreator.cs:96-101), and the templates are saved (MainForm.AutoUploader_FileToUploadOccured). It is not rolled back if the job is removed, fails or is canceled. |
| add-videos dialog (W3) | videos are created without saving; "Hinzufügen" saves each calculator's preview (SaveNextUploadSuggestions); "Abbrechen" saves nothing |
| W3 "T" (apply another template) | a new calculator per selected video starting at the template's current suggestion, and the suggestion IS saved at once, even if the dialog is canceled later (in memory; persisted with the next template save) (reading) |
| "Videos privat hochladen" (start-times dialog) | no publishAt and no advance |
| editing the template in W6 | the user can set the date directly |

So the old app advances the suggestion when a video is queued, not when it
is uploaded. ADD 2 asks to "keep correct behavior"; whether to advance at
queue time (old) or only after a successful upload is listed as SC11.

### 2.6 Start dates

- "Sofort starten!": each path's calculator starts at its template's
  NextUploadSuggestion.
- Start-times dialog: start = the date chosen per path ("Eigener
  Startzeitpunkt"), else the suggestion; private override per path; the
  global block (rarely applied, SC8).
- Add-videos dialog: start = suggestion of the nearest path's template;
  files without a path get a calculator for the empty template (no
  scheduling).

## 3. What scripts receive, and errors today

### 3.1 Information available to scripts

| Available | How |
|---|---|
| file path parts and template name | the 7 constants (1.3) |
| planned-video values | only through simple placeholders in the four text fields, not as variables in code |
| own variables | the shared script state: preparation script, earlier code blocks and fields, then the cleanup script |
| helper functions | ReadFile, FindNumber, RemoveLeadingZeros (1.7) |
| everything .NET offers | full trust, in the app process: file system, network, processes, environment, reflection, plus extra assemblies |

Not passed: the account (no channel name or id), other template settings
(category, privacy, schedule), the computed publishAt, the queue, and for
the cleanup script the upload result (video id or URL) or success details.
There is no sandbox: a script could read ./settings/accounts.json, which
holds the tokens (03 section 2.2), so "scripts never receive credentials"
(spec/06 rule 10, ADD 1) is not true for the old app in practice. A9 must
describe the sandbox approach (spec/04).

### 3.2 Errors today

| Case | What happens (Prog/ExpressionEvaluator.cs) |
|---|---|
| compile error in a code block | CompilationErrorException caught, logged at ERROR with the script text; the block becomes "" (:340-343) |
| runtime exception in a code block | the task is awaited inside the try, but only CompilationErrorException is caught, so the AggregateException leaves Evaluate. Called from the watcher or scan thread it is unhandled (the process may end); in the add-videos dialog it ends the background worker (reading). LF 6 ("runtime errors are swallowed") is corrected by this. |
| compile error in the preparation script | logged; the state is REPLACED by a fresh `using System;` script (:142-146), so the standard functions and the constants are gone for every code block of this video; those blocks then fail to compile and become "" |
| runtime exception in the preparation script | not caught; the evaluator constructor (`.Wait()`) throws and no video is created (reading) |
| error in a constant (template name with `"`) | compile exception not caught (reading) |
| cleanup script compile error | logged, ignored (:162-165) |
| cleanup script runtime exception | not caught; thrown from the completion action on the upload thread (reading) |
| endless loop or long work | no timeout anywhere; the calling thread (watcher, scan, add-videos worker, upload thread for cleanup) blocks forever |
| extra assembly not loadable | three error log entries, entry skipped (1.6) |
| unclosed placeholder or block | left as text, then `<` `>` stripped; W6 refuses to save such a template (1.8) |
| unknown placeholder | "" |
| result too long | cut to 100/5000/500 characters (title, description, tags) |

Logging: Evaluate logs the input text, every script source, every result
and the final text at INFO (:284-354), and CreateVideo logs the whole video
as JSON at INFO, including the playlist-service password
(Auto/Internal/Templates/TemplateVideoCreator.cs:131). The new app
logs script problems with template, field, script and reason (ADD 1,
DEC QL14) but never secrets.

DEC QL14 (empty result plus an explaining log entry, never crash, no
"needs attention") replaces all "not caught" rows above; a timeout is new
(spec/07).
