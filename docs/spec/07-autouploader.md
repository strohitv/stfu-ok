## AutoUploader and directory monitoring (PathWatcher)
Rebuild the AutoUploader: users configure directories, and new videos found
in those directories are queued automatically. The most suitable template is
selected for each video, and that template's script determines the metadata.

Behavior:
- Configuration per AutoUploader entry: directory path, the candidate
  template(s) for that directory (see Template selection), enabled flag,
  whether subdirectories are included, and the file types that count as
  videos. Stored in the database. Take the exact options from the C# app.
- Initial scan: whenever the upload routine starts, scan all configured
  directories for existing video files, as the old app does. Change
  notifications only report changes, never files that already exist.
- Live monitoring: while the upload routine is running, subscribe to change
  notifications for each directory using NATIVE operating system mechanisms
  where available. Do not poll when a native mechanism works.
- Fallback: detect when a native subscription is not possible or stops
  working, and fall back to regularly scanning the affected directory.
  - The polling interval is configurable (a global setting, with a sensible
    default and a minimum value).
  - Detect at least: registration failure, unsupported filesystems (for
    example network shares), watch limits being reached (for example inotify
    limits on Linux), overflow or lost events, and a watched directory being
    deleted, renamed or becoming unavailable (for example an unplugged drive).
  - The decision is per directory, not global: one directory may use native
    monitoring while another is polled.
  - When a directory becomes available again, retry the native subscription.
  - Show the current mode per directory (native, polling, unavailable) in the
    UI, with a log entry on every mode change.
- Safety rescan: native change notifications can silently miss events (for
  example lost or dropped events, a full event buffer, quirks of network or
  special filesystems, system sleep and wake). To catch such misses, directories
  in NATIVE mode are additionally re-scanned from time to time while the upload
  routine is running.
  - Same code path: the safety rescan uses exactly the same scan, readiness
    check, duplicate protection and queueing logic as the initial scan. There
    must be one single scan routine in the core, called from three places
    (initial scan, safety rescan, polling fallback). A file that is found by
    a rescan and also by an event must still be queued exactly once, and a file
    that is already waiting for its stability period must not be tracked twice.
  - Interval: a configurable global setting, with a sensible default and a
    minimum value (propose the values and justify them). It must be possible to
    turn the safety rescan off. It is a separate setting from the polling
    interval. Optionally allow a per-directory override if the C# app has a
    comparable concept. Do not add new settings beyond this without asking.
  - Triggers: besides the timer, run one rescan of the affected directory
    immediately after an overflow or lost-event signal, and (if the platform
    provides a reliable signal) after the system resumes from sleep. Check
    what is possible and describe it. Do not rescan a directory that is in
    polling or unavailable mode (polling already scans, and an unavailable
    directory cannot be scanned), and rescan when a directory returns to
    native mode.
  - Cost: a rescan must be cheap and must not disturb the user or other work.
    Stagger the rescans of different directories instead of running them at
    the same moment, never run two scans of the same directory at the same
    time (a guard in one place), avoid one database query per file (check the
    known files in batches), do not read file contents, and run on a
    background thread with low impact. Describe how very large directory trees
    and network shares are handled.
  - Diagnostics: when a rescan finds a video file that no event reported,
    write a warning to the log that names the directory (and the file name),
    so missed events can be noticed. Count such misses per directory. Whether
    repeated misses should make the app switch that directory to polling mode
    is an open question for me. Do not decide this yourself, list it in your
    open questions with options.
  - Lifecycle: rescans start and stop with the upload routine, and a rescan
    that is running when the routine stops ends cleanly.
- Readiness check: a new file must not be queued until it is complete.
  - Check that the file can be opened for writing.
  - Because Linux and macOS do not lock files being written, ALSO require
    that the file's size and modification time stay unchanged for a
    configurable stability period.
  - Ignore temporary and partial files (for example .part, .tmp, .crdownload,
    hidden files). Make the ignore list configurable.
  - Event bursts must be debounced and must not cause the same file to be
    processed twice.
- Duplicate protection: never queue the same file twice. Remember processed
  files in the database (for example by path, size and modification time) so
  files are not queued again after a restart. Handle files that are renamed,
  moved into the directory, modified after processing, or deleted before they
  were processed.
- Template selection: for each ready file, the core selects the most
  suitable template. Find out from the C# source how suitability is
  determined today and whether a directory can have several candidate
  templates. If this is undefined or unclear, do NOT invent a rule. Instead,
  propose options (for example explicit priority order, matching rules on
  file name or metadata, or a "matches" function in the template script),
  compare them, and list the decision as an open question.
  - Selection logic lives in the core as a separate, deterministic and
    testable component with defined tie-breaking.
  - Define what happens when no template fits (for example the file is not
    queued, or is queued as "needs attention"). Do not decide silently; list
    it as an open question.
  - The upload account is the account that owns the selected template.
    Neither the directory nor the file has its own account setting.
  - If the owning account is not signed in or its authorization is invalid,
    the entry is marked as needing attention with a clear message. This must
    not block entries of other accounts.
- Metadata via scripts: for each ready file with a selected template, run
  that template's script to determine title, description, tags and other
  metadata. Define clearly which information the script receives about the
  file (take this from the C# app). Script runs are automatic and
  unattended, so they need a timeout and error handling. A failing script
  must never crash or stop the watcher. It marks that queue entry as needing
  attention, with a clear message.
- Lifecycle: watchers start and stop with the upload routine, must shut down
  cleanly with the application, and must not leak threads or native handles.

Architecture:
- The core defines an outbound port for directory monitoring (for example
  DirectoryChangeSource) that delivers technology-neutral events: file
  created, modified, deleted, moved, overflow, and "source unavailable".
- Adapters implement the port: one native adapter per operating system
  where needed, and one polling adapter. A selection component in the
  adapter layer chooses and falls back per directory. The core must not know
  how events are produced.
- The AutoUploader use case (initial scan, safety rescan, readiness check,
  duplicate protection, template selection, script call, queueing) lives in
  the core and is fully testable with a fake DirectoryChangeSource and a
  controllable clock. The timing of rescans comes from an injectable scheduler
  and clock, never from real sleeping.
- Native mechanisms (my understanding, which you must VERIFY and not assume):
  - Windows: ReadDirectoryChangesW (this is what the old app used).
  - Linux: inotify, which needs one watch per directory.
  - macOS: FSEvents. The JDK's WatchService may not be native on macOS and
    may poll internally. Check how the JDK's WatchService behaves on each OS
    and in the JDK version you choose. If it is not truly native on an OS,
    propose a solution (for example a well-maintained library or the Foreign
    Function & Memory API), compare options, and justify the choice and any
    new dependency.
  - Handle recursive watching correctly on each OS.
- Native access: if you use native calls or libraries that need them, make
  sure the required JVM options (for example native access flags) and jlink
  modules are included in the packaged builds.

UI:
- A management view (FXML) for AutoUploader entries: add, edit, remove,
  enable/disable, assign candidate templates, and see the monitoring mode
  and the last detected file per directory.
- A settings area for polling interval, safety rescan interval (including
  turning it off), stability period, and ignore patterns.
- Use custom components for list entries, following the UI rules above.

Tests:
- Core: use a fake DirectoryChangeSource and a fake clock to test the initial
  scan, debouncing, the readiness and stability check, duplicate protection,
  template selection (including ties and no match), and the handling of
  script failures.
- Core, safety rescan (fake clock, fake scheduler, fake source):
  - a rescan finds a file whose event was never delivered, and queues it once
    after its stability period,
  - a file found by both an event and a rescan is queued exactly once,
  - a rescan runs only for directories in native mode, not for polling or
    unavailable ones, and starts again when a directory returns to native
    mode,
  - a rescan is triggered immediately by an overflow event,
  - it runs after the configured interval, not earlier, and not at all when
    turned off,
  - two scans of the same directory never run at the same time,
  - rescans of several directories are staggered,
  - a rescan that finds a missed file writes the warning and increments the
    miss counter,
  - a rescan in progress ends cleanly when the upload routine stops,
  - a directory that disappears during a rescan does not crash it.
- Adapters: integration tests with real temporary directories for each
  adapter, run on every OS in the CI matrix. Include tests for copying a
  large file, deleting or renaming the directory, and many files arriving at
  once. Add a test adapter or wrapper that deliberately drops events, to prove
  end to end that the safety rescan still queues the files.
- Fallback: tests that force native registration to fail and prove that the
  directory is polled and the mode is reported. Also test the return to
  native monitoring.
- Contract tests that run the same scenarios against every implementation of
  the directory monitoring port.

