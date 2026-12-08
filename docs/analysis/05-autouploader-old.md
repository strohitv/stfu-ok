# 05 AutoUploader, template selection, archive, run control, taskbar (step A5)

Source: legacy-csharp/ (read-only). Paths relative to it; Auto =
STFU.Lib.Youtube.Automation, AU = STFU.Executable.AutoUploader. The old app
was not run; "(reading)" marks conclusions drawn from code paths only.

## 1. Watching and scanning

### 1.1 Start and stop

- "Sofort starten!" (MainForm.btnStartClick) needs an account and at least
  one active path. It builds one ObservationConfiguration per ACTIVE path
  (not Inactive) with that path's template (by SelectedTemplateId) and calls
  AutomationUploader.StartAsync. The start-times variant is in section 3.3.
- AutomationUploader.Start (Auto/AutomationUploader.cs:215-250): sets the
  account (the single account), builds the TemplateVideoCreator from all
  configurations not marked IgnorePath, then for every configuration whose
  directory EXISTS at that moment:
  1. FileSearcher.SearchFilesAsync (initial scan, one background task per
     path, all paths in parallel),
  2. DirectoryWatcher.AddWatcher (live events),
  and finally starts the queue runner (YoutubeUploader.StartUploader).
  A directory that does not exist at start is skipped for the whole run;
  there is no retry when it appears later.
- Stop: "Abbrechen!" cancels searcher (flag only), watchers (disposed) and
  all uploads. The watchers also stop when the queue runner becomes
  NotRunning, and through the end-action logic (section 3.1).

### 1.2 Live events (Auto/Internal/Watcher/DirectoryWatcher.cs)

- .NET FileSystemWatcher (ReadDirectoryChangesW on Windows), one per filter
  pattern per path (the filter string is split at ";", each part trimmed).
- NotifyFilter: attributes, creation time, directory name, file name, last
  access, last write, security, size. IncludeSubdirectories = "search
  recursively".
- Handled events: Created, Changed, Renamed (new name). Deleted is not
  handled. The Error event (buffer overflow, directory gone) is not handled,
  so a lost watcher or lost events go unnoticed. InternalBufferSize is the
  default (8 KB).
- Every event whose name passes the video check (1.3) is forwarded to
  AutomationUploader.OnFileToUploadOccured. A file being copied produces a
  Created and many Changed events; the duplicate check (section 2.3) makes
  sure it is queued only once, on the FIRST event, while it is still being
  written. The only readiness check happens later, when the upload starts
  (busy loop until the file opens for writing, 04 section 1.4).
- A second watcher for the same directory is not added (case-insensitive
  full path), but the path container already prevents duplicate paths.
- The "search hidden" option is not used by the watcher: with recursion on,
  events from hidden subdirectories are processed too.
- Event handlers run on thread-pool threads without try/catch. An exception
  while creating the video (for example the file vanished before the
  template lookup lists its directory) is unhandled and can end the process
  (reading).

### 1.3 Video recognition and ignore rules

- Filter: the path's patterns (default for a new path "*.mp4;*.mkv"),
  evaluated by Directory.GetFiles/FileSystemWatcher pattern rules of .NET
  Framework (case-insensitive on Windows; the known quirk that a 3-letter
  extension pattern also matches longer extensions, for example "*.mp4"
  matching ".mp4x", applies there; verify when porting the matching).
- AND the extension list of Lib.Common/IsVideoAnalyzer.cs (case-insensitive
  "ends with"): .mkv .mov .mp4 .avi .wmv .mpegps .flv .3gp .webm .ogv .mpg
  .mpeg .m2v .3g2 .ogg (".webm" is listed twice).
- Underscore rule: the initial scan skips files whose NAME starts with "_".
  For watcher events the check is on `e.Name`, which is the path relative to
  the watched directory; a file "sub\_x.mp4" in a subdirectory therefore is
  NOT ignored by the watcher, but is ignored by the scan (reading).
  Directories starting with "_" are not ignored.
- No temporary-file rules (.part, .tmp, ...), no stability period. The spec
  adds both (spec/07): deliberate improvement.

### 1.4 Initial scan (Auto/Internal/FileSearcher.cs)

- Per directory: if "search hidden" is off and the DIRECTORY has the hidden
  attribute, skip it (this includes the configured top directory). Hidden
  FILES are not filtered.
- For each filter pattern separately: list matching files of this directory
  only, sort them by the path's search order, and report every file that
  passes the underscore and video checks.
- Then, if recursive, descend into each subdirectory (depth-first, in the
  order the OS lists them) and repeat.
- Consequences: the search order applies within one directory and one
  filter pattern only. All "*.mp4" files of a directory come before its
  "*.mkv" files; parent directory files come before subdirectory files;
  paths are scanned in parallel, so the queue order across paths is not
  deterministic (reading).
- Search orders (FoundFilesOrderByFilter, UI texts in 02-ui.md W8): name
  ascending (default) / descending, creation time oldest / newest first,
  last write time oldest / newest first, size smallest / largest first.
  Times compared in UTC; names compared with the .NET default string
  comparer (culture-sensitive).
- Errors: UnauthorizedAccessException ends the scan of that directory tree
  with a log entry; other exceptions (for example a directory removed during
  the scan) are not caught in the async task (reading).
- Cancel only sets a flag that is overwritten immediately (State = Running
  right before the check), so a running scan cannot be stopped (reading).
- Found files go through the same handler as watcher events
  (OnFileToUploadOccured), so scan and watcher share duplicate check,
  template selection and queueing. This matches the spec's "one scan
  routine" idea only partly: there is no rescan and no polling.

### 1.5 Path options and their coupling (Auto/Paths/Path.cs)

| Option | Meaning | Rule |
|---|---|---|
| Fullname | directory | unique, case-insensitive full path (PathContainer.SamePathUsed); checked on add only, not when editing |
| Filter | ";"-separated patterns | default "*.mp4;*.mkv" |
| Inactive | not watched, not offered in the start-times dialog | ActivePaths = not Inactive |
| SearchRecursively | include subdirectories | switching it off also switches SearchHidden off |
| SearchHidden | descend into hidden directories | switching it on also switches SearchRecursively on |
| SelectedTemplateId | the one template | 0 = default template; deleting a template moves its paths to 0 |
| SearchOrder | order of found files (1.4) | default name ascending |
| MoveAfterUpload, MoveDirectoryPath | move after success (2.5) | - |

Order of the path list matters: it is the tie-breaker in section 2.1.

## 2. Template selection, duplicates, ignore rules, move after upload

### 2.1 Closest-path rule (Path.GetDifference, Auto/Paths/Path.cs:64-106)

Candidates: the run's configurations whose directory exists
(TemplateVideoCreator.cs:35, :138). For a file F and a path P:
1. If F is listed by P's filter directly in P's directory: distance 0.
2. Else, if P is recursive and F is listed by P's filter in F's OWN
   directory: distance = number of parent steps from F's directory up to P,
   comparing full paths case-insensitively.
3. Else: no match (null).
"Listed by the filter" means: the directory is listed with each pattern and
F must be among the results (name compared case-insensitively). So the file
must exist when the rule runs.

Winner: smallest distance; on equal distance the configuration that comes
first (path list order, because LINQ OrderBy is stable).

Bug in step 2 (reading): the upward walk stops at the file system root when
it never reaches P, and still returns the number of steps. A recursive path
therefore "matches" every file anywhere, with distance = depth of the file's
directory. Example: recursive P = D:\rec, F = C:\other\x.mp4 gives
distance 2 and P's template is used. Inside the AutoUploader this hardly
matters (files come from watched directories), but in the add-videos dialog
(W3), where any file can be chosen, a file outside all paths gets the
template of a recursive path instead of the empty default. See
docs/SPEC-CHANGES.md SC6.

The add-videos dialog (W3) uses the same rule over ALL paths, including
inactive ones (AddVideosForm passes every path), but also only paths that
exist.

### 2.2 Default template

- No match: an EMPTY `new Template()` is used, not the user's template with
  id 0 (TemplateVideoCreator.cs:37-42). Its defaults (Auto/Templates/Template.cs):
  empty title, description, tags and thumbnail; category 20 "Gaming";
  privacy private; license youtube; embeddable on; public stats off; notify
  subscribers on; auto levels and stabilize off; no scheduling; no playlist;
  desktop notifications for "finished" and "failed" on, others off; no mail.
- An empty title is not a valid YouTube title, so such an upload fails at
  session start and ends as Error after 10 attempts (reading; YouTube
  requires a title, verify in the adapter tests).
- The template with id 0 ("Standard-Template", cannot be deleted) is the
  default for PATHS: a new path gets template 0, and paths of a deleted
  template are switched to 0.
- DEC QL13 says "empty default template when none matches", which is the
  `new Template()` behavior. The empty title problem is listed in SC6.

### 2.3 Duplicate check (AutomationUploader.cs:351-353)

A found file is queued only if:
- its name does not start with "_" (see 1.3 for the subdirectory gap),
- no job in the QUEUE has the same full path (`FullName.ToLower()`),
- no job in the ARCHIVE has the same full path (same comparison).

Notes:
- Case-insensitive on every OS (ToLower, current culture); on Linux two
  files differing only in case would be treated as one. ADD 3 asks to verify
  case rules per OS: the new app should compare normalized absolute paths,
  case-insensitively on Windows and macOS default volumes, case-sensitively
  on Linux (proposal, A9).
- Paths are compared as strings, without resolving "..", links or short
  names (the scan and the watcher both produce full paths).
- A moved file (2.5) is stored with its NEW path, so its original path is no
  longer in the archive; that is fine because the file is gone.
- Size and modification time are not used (DEC QL12 keeps it that way).
- YoutubeUploader.QueueUpload has a second check (same video object and
  account), which never matters for new files.

### 2.4 Ignore rules

| Rule | Where | Persisted |
|---|---|---|
| file name starts with "_" | scan and watcher (1.3) | fixed rule |
| file is in the archive ("Videos, die nicht hochgeladen werden sollen") | duplicate check | archive.json |
| path inactive | not watched | paths.json |
| "Pfad dieses mal nicht überwachen" (IgnorePath) | start-times dialog only, for this run | no |
| hidden directory, when "search hidden" is off | scan only | paths.json |

The "list of videos that must not be uploaded" is the archive itself, not a
separate list. "IgnorePath" is not a stored per-directory flag but a per-run
option of the start-times dialog (LF 5 and ADD 3 describe it as a flag; see
SC7).

### 2.5 Move after upload (AutomationUploader.MoveVideo, :381-437)

Registered as a completion action when the job is created (also for jobs
from the add-videos dialog when the nearest path has the option,
MainForm.addVideosToQueueButton_Click). After a successful upload:
1. Skip if the source file no longer exists.
2. Create the target directory if missing; on failure log and stop.
3. Target name = original name; while a file with that name exists, try
   "<name> (2)<ext>", "<name> (3)<ext>", ... (counter starts at 2, a space
   before the parenthesis).
4. File.Move, then set the job's video path to the new location.
5. Any exception is logged at INFO and ignored; the upload stays
   successful.
Order of completion actions: cleanup script first, then move (both added to
the same event in that order). The cleanup script is awaited synchronously.
Completion actions run again when a finished job is edited (04 section 1.7,
SC5 decided: once per job). File.Move across drives copies and deletes.
