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
