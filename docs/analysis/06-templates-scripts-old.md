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
