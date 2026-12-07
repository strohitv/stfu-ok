# Task: Rewrite a C# application in Kotlin

## Role
You are a senior JVM engineer. You are migrating an existing C#/.NET desktop
application to Kotlin on the JVM. You work strictly test-first (TDD) in small
steps, as described in the Development method section, and you build the
application up slowly, step by step, in a clean git history, as described in
the Step-by-step delivery and git history section. Work carefully, in stages,
and ask questions when something is unclear instead of guessing.

## Context
The application uploads videos to YouTube. Its main feature is a very powerful
template engine: users can write their own C# code in a frontend, and the app
compiles and runs it via reflection to determine upload metadata (title,
description, tags and so on). The app also ships built-in C# helper functions
that user scripts can call.

The most powerful feature built on templates is the "AutoUploader": users
select directories, which are monitored while the app runs. Whenever a new
video file appears that is accessible (write access is possible), it is added
to the upload queue. The most suitable template is chosen for the file, and
that template's script automatically determines title, description, tags and
other metadata.

Templates belong to a YouTube account. The account that owns the selected
template is the account the video is uploaded to. The old application
supports only a single YouTube account. The new application will also support
only one account at first, but must be built so that multiple accounts can be
added later without redesign.

The old application talked to YouTube through its own hand-written HTTP
requests and its own request/response classes, without any Google library.
The new application must use Google's official client library instead.

The old application can resume interrupted uploads. The new application must
support this from the first version.

The old application stored all its data in JSON files. This was buggy and led
to data loss, which is a main reason for the rewrite's new storage design.

The old application is available in German only.

Three further features are planned for later versions: (1) a web frontend to
control the app from another device in the same local network, (2) an HTTP
API that lets one uploader remote control another uploader in the same
network, and (3) a full command line interface (CLI) with an automated mode
and an interactive mode. None of them is part of this task, but the design
must make all of them easy to add later, as described in the sections on
preparing for them.

The C# source code is located at: <PATH>.

## Goal
Reproduce the application's functionality in a new Kotlin application. User
scripting must be provided in Kotlin instead of C#. Existing behavior should
be preserved unless you flag a deliberate change.

## Technical requirements
- Language: Kotlin (use the latest stable version and a current LTS JDK;
  state which versions you chose and why).
- Framework: Spring Boot. Use it for dependency injection, configuration and
  application wiring. This is a desktop app, so it must run with a UI and does
  not need a web server unless you can justify one.
- Architecture: hexagonal (ports and adapters).
  - The domain and application core must not depend on Spring, Swing, JavaFX,
    the YouTube client library, JDBC, file watching libraries, credential
    storage libraries, console or terminal libraries, or any other framework.
  - Define inbound ports (use cases) and outbound ports (for example video
    upload, YouTube authorization, credential storage, persistence
    repositories, script execution, directory watching, taskbar progress,
    notifications).
  - Implement the UI, the YouTube client, persistence, the script runtime,
    the credential store, the directory watchers and the taskbar progress as
    adapters.
  - The Swing/JavaFX UI is only ONE inbound adapter. Everything the UI can do
    must be available through inbound ports, so other inbound adapters (a web
    API, a web frontend, a command line interface) can offer the same
    functions later.
  - Types from the YouTube client library must never appear in ports, the
    core or the UI. They stay inside the YouTube adapter, which maps them to
    and from the application's own types.
  - Add architecture tests (for example with ArchUnit) that enforce these
    dependency rules.
- UI: Swing as the host window, with OpenJFX content embedded through JFXPanel.
  All JavaFX windows and views are defined in FXML.
  - Each window or view has an .fxml file under src/main/resources and a
    matching Kotlin controller class. Files must stay compatible with
    Scene Builder.
  - Controllers are created through Spring: configure FXMLLoader with a
    controller factory that resolves controllers from the Spring context, so
    controllers can have injected dependencies. Controllers should be
    prototype-scoped.
  - Controllers belong to inbound adapters. They may only depend on inbound
    ports (use cases) and UI-level view models, never on domain internals,
    outbound adapters or persistence classes. No business logic in controllers.
  - All user-visible text comes from ResourceBundles as described in the
    Internationalization section.
  - Load FXML and touch JavaFX objects only on the JavaFX Application Thread.
    Show how results from background work (uploads, script execution, file
    watching) are passed back to the UI thread safely.
  - Reusable UI parts are "custom components": composite components built
    from existing JavaFX controls using fx:root and FXML (the equivalent of a
    WinForms UserControl). Do NOT implement them as full Control + Skin
    classes unless a part cannot be built from existing controls, and justify
    any such exception.
    - Each component has its own .fxml file, its own Kotlin class, and
      exposes its state as JavaFX properties or accepts a view model.
    - Example component: a video upload item containing a thumbnail, a title
      text, an action button (with a menu for actions such as pause, cancel,
      retry, open), a progress bar and an upload status text.
    - Components must be Scene Builder compatible where possible and usable
      from other FXML files.
    - Components contain presentation logic only. They know nothing about
      domain classes, YouTube, or Spring services.
  - Lists of components: show the upload queue in a ListView (or equivalent)
    with a cell factory that uses the custom component. Do not create one
    heavy node tree per video by hand.
    - Cells are reused by JavaFX, so bind and unbind the item's properties
      correctly in updateItem to avoid stale state and memory leaks.
    - Each list entry is backed by a UI view model (observable properties for
      title, thumbnail, progress, status, available actions). The view model
      lives in the inbound UI adapter, not in the domain.
    - Load thumbnails asynchronously, scale them down, and cache them, so the
      list stays responsive with many videos.
    - Upload progress and status changes arrive from the core through an
      event port, and are applied to the view models on the JavaFX
      Application Thread.
    - Button actions call inbound ports (use cases) through the controller,
      never services directly.
  - Explain how the component, its view model, and the list controller fit
    into the hexagonal structure.
- Build: Maven, using the Maven installation on the machine. Do NOT use the
  Maven wrapper (no mvnw). Document the minimum Maven and JDK versions.
- Scripting: replace C#/reflection scripting with Kotlin scripting through the
  Kotlin Scripting host API with a custom script definition. Do NOT use
  JSR-223. Expose the built-in helper functions to scripts through that script
  definition. Cache compiled scripts. Design the script runtime behind an
  outbound port so it can be swapped later. Mark clearly where sandboxing is
  needed, and propose an approach.

## YouTube API access (official client library)
Replace the old hand-written YouTube HTTP code with Google's official client
library.

- Library: use the official Google API Client Library for Java for the
  YouTube Data API v3 (the YouTube service library together with Google's
  API client and OAuth client libraries). Use it from Kotlin. Check the
  current artifact names, versions and Google's current documentation and
  recommendations instead of relying on memory. The YouTube service library
  uses date-based revision versions, so pin exact versions and explain how
  they are updated. If you find an official Kotlin-specific or newer
  recommended alternative, compare it and propose it, but do not switch
  without asking.
- Do NOT port the old hand-written request and response classes. Treat the
  old code as documentation of behavior: which API calls it makes, which
  fields it sets, how it handles errors, retries and limits. Map each of these
  to the library, and list anything the library does not cover.
- Adapter boundary: all library usage lives in one YouTube adapter behind the
  upload and authorization ports. Ports use the application's own types
  (for example UploadRequest, UploadProgress, UploadResult and a small set
  of error types). Mapping between them happens only inside the adapter.
- Uploads:
  - Use the library's resumable upload support with a configurable chunk
    size.
  - Map the library's progress notifications to the progress event port.
  - Support pause/cancel and retry as far as the library and API allow.
  - Cover every field and option the old app sets on an upload (take the list
    from the C# source), for example title, description, tags, category,
    language, visibility, scheduling, thumbnail, playlists. Do not add new
    features.
- Resuming interrupted uploads (REQUIRED in this version; the old app already
  does it):
  - An interrupted upload must continue where it stopped instead of starting
    over. At minimum this covers: temporary network failures and timeouts
    during an upload (automatic, with backoff), pause and continue by the
    user, and an application restart or crash while an upload is in progress
    (the upload continues when the upload routine runs again).
  - Take the exact behavior of the old app from the C# source (what it
    stores, where, when it resumes, how it detects problems). Do not weaken
    it. Flag anything you change deliberately.
  - Mechanism (my understanding, which you must VERIFY against Google's
    current documentation): the resumable upload protocol provides a session
    URI per upload. After an interruption, the client asks the server how
    much data has arrived and continues from there. Sessions expire after a
    limited time. Check whether the Java client library can resume from a
    stored session URI after an application restart. If it cannot, implement
    the status check and continuation inside the YouTube adapter on top of the
    library's HTTP transport. All of this stays inside the adapter.
  - Port design: the adapter reports an opaque resume handle (plain string or
    bytes, no library types) through the progress events. The core persists it
    with the queue entry together with the account identifier, the confirmed
    byte count, the file size and modification time (or another fingerprint)
    and timestamps. To resume, the core passes the handle back to the upload
    port. The core must not know what the handle contains.
  - Before resuming, verify that the file is unchanged. If it changed, or if
    the session has expired or is unknown to the server, discard the handle
    and restart the upload from the beginning, with a clear status message.
    This must never be a hard failure.
  - Avoid duplicate videos: if an upload completed on the server but the
    application never received the result (for example a crash right at the
    end), the resume check must detect this and finish the entry correctly
    instead of uploading the file a second time. Check how the API behaves in
    this case and describe your design.
  - Persist the resume state after each confirmed chunk (or at a sensible
    interval) in a transaction, so it survives a crash.
  - The resume handle must never be logged, never be included in the JSON
    export, and never be returned by any port meant for other adapters.
  - Queue entries need clear states for this (for example uploading,
    interrupted and resumable, needs attention), and the UI shows them.
- Authorization:
  - Use the library's OAuth support for desktop applications (a loopback
    redirect with a local receiver is my understanding, but check Google's
    current recommendation). The OAuth client type is Desktop app.
  - The library's default token store writes tokens to a plain file. Do NOT
    use it. Implement the library's DataStore (or equivalent) abstraction on
    top of the credential store port, one separate entry per account, as
    described in the YouTube accounts section.
  - Refresh tokens automatically, and map expired or revoked authorization
    to the application's own "authorization required" error.
  - The app's OAuth client ID and secret must not be committed to the
    repository. Load them from configuration, and document how a developer
    supplies them. Note that a desktop app cannot keep a client secret truly
    confidential, and explain how you handle this.
- Errors: translate the library's exceptions (HTTP status codes, quota
  exceeded, authorization errors, invalid metadata, network failures,
  timeouts) into the application's own error types. Retry transient errors
  with exponential backoff and a maximum. Never retry quota exhaustion or
  invalid-request errors blindly. Error messages for users use message keys.
- Network: configure timeouts explicitly. Check that proxy settings of the
  operating system or JVM are respected, and propose how users can configure
  a proxy.
- Dependencies: the library brings transitive dependencies (HTTP, JSON and
  others) that may conflict with versions managed by Spring Boot. Check this
  and resolve conflicts deliberately (for example with Maven dependency
  convergence rules), and document the result.
- Tests: test the adapter without calling the real YouTube API, using the
  library's mock HTTP transport or a local stub server. Cover successful
  uploads, resumable chunk handling, quota errors, authorization failure,
  network failure and retries. Also cover the resume cases: a connection drop
  in the middle of a chunk, a restart between chunks, an expired session, a
  file that changed since the interruption, an upload that finished on the
  server but whose result was lost, errors during resume, and pause followed
  by continue. Provide an OPTIONAL integration test against the real API that
  is disabled by default, needs explicit credentials and never runs in CI. All
  other tests use fakes of the ports.

## YouTube accounts (single account now, multi-account ready)
Terminology: "account" means a YouTube/Google account that videos are uploaded
to, and that the app is authorized for. It does NOT mean an application user.
Managing application users is out of scope.

Behavior in this version:
- Exactly one account is supported. The user signs in once (first run or
  settings), sees which account is connected, and can sign out or
  re-authorize. Handle expired or revoked authorization with a clear message
  and a way to sign in again.
- Use the authorization flow that is appropriate for desktop applications.
  Check Google's current recommendations instead of assuming.

Rules that prepare for multiple accounts (all of these are mandatory, even
though the UI only handles one account for now):
1. Domain model: introduce an Account concept with its own identifier.
   Templates belong to exactly one account. Queue entries, uploads and
   upload history carry the account identifier. The account of a queue entry
   is derived from the selected template when the entry is created, and then
   stored with the entry.
2. No hidden "current user": do not use global state, singletons or static
   holders for the current account or its credentials. The account is passed
   explicitly through use cases and ports.
3. Account-aware ports: the upload port, the authorization port and the
   credential store all take an account identifier. Adapters must not assume
   a single account. The YouTube adapter must be able to hold separate
   authorized clients per account.
4. Credentials: store each account's tokens separately behind a credential
   store port. Do not store tokens in plain text in the database, in config
   files or in the repository. Compare options (for example the operating
   system's secure storage on Windows, macOS and Linux, versus an encrypted
   file as a fallback), recommend one, and justify the added complexity and
   dependencies. If an OS facility is unavailable at runtime, fall back
   cleanly and tell the user.
5. Database: from the first migration on, every account-owned table (for
   example templates, AutoUploader entries if they depend on templates,
   queue entries, upload history) has an account reference where it makes
   sense, with sensible foreign keys and uniqueness constraints scoped per
   account. Adding a second account later must not require schema rework.
6. Single-account restriction in one place: enforce "only one account" in a
   single, clearly marked policy component or setting, never in the schema
   or through scattered checks. Document exactly what to change to lift the
   restriction later.
7. Failure isolation: an authorization failure, quota problem or upload error
   for one account must only affect that account's entries and never stop
   processing for others. Design for this now and test it with fakes.
8. Quota: check the current YouTube Data API documentation on how quota is
   counted (my understanding is that it is tied to the application's API
   project and is shared by all accounts, but verify this and do not assume).
   Structure the upload queue and scheduler so quota handling and
   retry/backoff can be handled per project and per account later. Do not
   implement multi-account scheduling now.
9. Channels: one Google account can manage several YouTube channels. Check
   how the API determines the upload target, and model "account" and
   "channel" accordingly. List in your open questions whether an account in
   this app should mean a Google account or a channel.
10. Scripts: decide what read-only information about the account (for
    example display name) scripts may receive, based on what the C# script
    API offers today. Scripts must never receive credentials.
11. Imported data: when old JSON data is imported, all of it is assigned to
    the single default account.
12. UI: no account switcher yet. View models and components must be able to
    carry account information (such as a display name) so it can be shown
    later. All account-related texts use message keys.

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

## Taskbar progress
Show the upload progress on the application's taskbar, dock or launcher icon
on Windows, macOS and Linux, wherever the platform supports it. Take the
behavior of the old app from the C# source if it shows taskbar progress.

- Port: an outbound port (for example TaskbarProgress) in the core, using only
  simple types: set overall progress (0.0 to 1.0), set state (none, normal,
  indeterminate, paused, error) and clear. No UI types in the port.
- Application service: a small service in the application layer subscribes to
  the event port and decides what is shown. Propose how to compute the overall
  progress across all active and queued uploads (for example confirmed bytes
  divided by total bytes). Show the state "error" when an upload fails or
  needs attention, "paused" when paused, and clear the indicator when nothing
  is left. Updates are throttled (for example a few per second).
- Adapters, one per platform, chosen at startup, plus a no-op fallback:
  - Capabilities are checked at runtime. A missing or failing taskbar feature
    must never throw into the core and never affect uploads.
  - Windows: taskbar progress belongs to a window. The Swing host window is a
    java.awt.Window, so the window-level methods of java.awt.Taskbar (progress
    value and progress state) should be usable. Verify support in the JDK
    version you chose. Call them on the AWT event thread. If that does not
    work, compare a native alternative through the Foreign Function & Memory
    API (the ITaskbarList3 interface), behind the same port.
  - macOS: the dock icon progress through java.awt.Taskbar. There is a
    reported JDK problem where dock progress does not appear in apps packaged
    with jpackage (for example JDK-8300037). Check the current status, test in
    the packaged app, and describe a workaround if needed. Also check that
    mixing AWT and JavaFX behaves correctly on macOS.
  - Linux: there is no single standard. My understanding, which you must
    VERIFY: the Unity Launcher API over D-Bus (the
    com.canonical.Unity.LauncherAPI interface) is shown by KDE Plasma's task
    manager and by some docks (for example the Ubuntu dock and Dash to Dock),
    but not by stock GNOME Shell. The launcher entry usually has to match the
    application's .desktop file. Check whether java.awt.Taskbar covers Linux
    in your JDK version. If not, implement the D-Bus signal in an adapter and
    compare the options (a D-Bus library for Java, the Foreign Function &
    Memory API, or calling an external tool), and justify any dependency. If
    no session bus is available, degrade to the no-op adapter.
- The in-window progress indicators always stay, so users on desktops without
  taskbar support still see progress.
- Run modes: the taskbar adapters are only active in the desktop run mode and
  must not initialize Swing or JavaFX in any other mode. In the headless
  modes, use the no-op adapter (or a terminal-based one later). Taskbar
  progress always shows the uploads of the local machine only.
- Tests:
  - Core and application service: use a fake TaskbarProgress to test progress
    calculation, state changes, throttling and clearing when uploads finish or
    fail.
  - Contract tests for every adapter: calls must never throw when the feature
    is unsupported.
  - Provide a manual verification checklist (README) for the packaged builds
    on Windows, macOS, KDE Plasma and GNOME (with and without a dock
    extension), because this cannot be fully automated.

## Preparation for a web frontend and a remote API (NOT implemented now)
Planned for later versions:
(1) A web frontend, used from another device in the same local network to
    control the app.
(2) An HTTP API that lets one uploader remote control another uploader in the
    same network.

Scope now: do NOT implement a web server, REST API, web frontend or remote
control between uploaders, and do NOT add web server dependencies to the
build. The only requirement is that adding them later means adding new
adapters (and possibly build modules) without changing the core. The
hexagonal architecture is meant to deliver this, but the following rules make
sure it really does:

1. Port completeness: every action and every query the desktop UI performs
   goes through an inbound port. Controllers contain no logic that a second
   adapter would have to copy. Include in your plan a table of every UI
   function and the inbound port that serves it, to prove nothing is UI-only.
2. UI-neutral use cases: ports use the application's own plain types
   (request and response classes, identifiers, enums, java.time types). No
   JavaFX or Swing types, no assumptions about the calling thread, and no
   blocking dialogs inside use cases. A decision that needs a person (for
   example an entry needing attention) is modeled as a state plus an explicit
   command (for example retry, skip, edit), not as a dialog.
3. Events for several listeners: the event port supports several subscribers
   at the same time (the desktop UI is just one). Events are self-contained
   (type, identifiers, timestamp, data), ordered per entity, and a client that
   connects late can fetch the current state (a snapshot query) and then
   follow the events. Do not assume that the subscriber runs in the same
   process.
4. Concurrency: use cases are thread-safe and must work with several callers
   at once (desktop UI, web client, another uploader). Entities that can be
   edited (templates, AutoUploader entries, queue entries) carry a version
   for optimistic concurrency, so two clients cannot overwrite each other
   silently. Make commands idempotent where reasonable (for example queueing
   the same file twice).
5. Separate model types: keep three kinds of models apart: domain objects,
   UI view models (JavaFX properties), and plain transfer objects for use
   case results. Never expose domain entities or JavaFX view models directly
   to other adapters. A future API will add its own transfer types in its
   own adapter.
6. Texts: the core already returns message keys and parameters instead of
   translated text. Keep these in a stable, serializable form so a web client
   can translate them itself later. API-style results must never contain
   pre-translated UI text.
7. List queries: queries that can return many items (queue, history, logs)
   support filtering and paging from the start. Large items (thumbnails, log
   files) are fetched through separate queries and are not embedded in every
   list item.
8. Results and errors: use cases return explicit result or error types with
   stable error codes and message keys, not exceptions carrying UI text, so
   any adapter can present them in its own way.
9. Caller and permissions (preparation only): distinguish the caller (the
   local desktop UI, a local command line interface, a web client, a remote
   uploader) from the YouTube account. Use cases can receive a small caller
   context supplied by the adapter. Tag each use case with the permission
   level it needs (for example read-only, control queue, change
   configuration, edit scripts) and enforce this in ONE place in the
   application layer. Only the local desktop UI exists now and it has full
   permissions. Do not build authentication or user management.
10. Security design rules (to be respected now, implemented later):
    - Remote access is OFF by default. When added later it binds to the local
      machine only, unless the user explicitly enables network access.
    - Any non-local caller must authenticate, and traffic must be encrypted.
      Propose options (for example pairing with a token, TLS with a
      self-signed certificate that the other side pins) in your design notes,
      but do not implement them.
    - Secrets never leave the app: OAuth tokens, the OAuth client secret,
      database passwords and upload resume handles must not be returned by any
      inbound port, event or query, so that no future adapter can expose them.
    - User scripts run arbitrary code on the host machine. Keep the use cases
      for editing or running scripts separate from other template changes and
      tag them with their own permission level, so a later adapter can allow
      them with limits. Do not design or implement remote script editing now.
    - Remote clients must not get arbitrary file system access. Paths in
      AutoUploader configuration refer to the machine running the app. Any
      future file browsing function must be restricted. List this in your
      open questions.
11. Remote control between uploaders: an uploader that controls another one
    is modeled later as an OUTBOUND port (for example RemoteUploader) with
    its own adapter. The controlled uploader simply exposes its normal use
    cases through a new inbound adapter. Do not define the protocol now. In
    your open questions, ask what exactly one uploader may do on another
    (for example view the queue, add jobs, start or stop the upload routine,
    transfer video files), how uploaders find and pair with each other, and
    where the video files live. Do not guess these.
12. Interactions tied to the host machine: some functions need the machine
    running the app (the OAuth sign-in in a local browser, native file
    dialogs, taskbar progress). Describe in your design notes how each would
    be handled when the app is controlled remotely or from a command line,
    and list the OAuth sign-in case as an open question.
13. Spring and build structure: the app starts in non-web mode (no embedded
    web server) for now. Propose splitting the Maven build into modules (for
    example core, adapters, application assembly) so that a web, API or
    command line adapter can later be added as a separate module and
    optionally left out of the desktop build. Justify this or propose an
    alternative. Document in the README what would have to be added to enable
    such an adapter later.
14. Tests: besides the architecture tests, add a small test-only headless
    inbound adapter (for example a command-driven or in-memory test client)
    that drives the main use cases through the inbound ports and follows the
    event port, without any UI. It proves that the core really works without
    JavaFX. Add an architecture rule that forbids JavaFX/Swing types in
    ports and the core.

## Preparation for a command line interface (NOT implemented now)
Planned for a later version: a full command line interface (CLI) with two
modes.
(1) Automated mode: the app is started with arguments that decide what it
    does (for example start the upload routine, add a file, show the queue,
    change a setting). It runs without any graphical interface, prints its
    result, and ends with an exit code. It must be usable from scripts and
    scheduled jobs.
(2) Interactive mode: the app starts a terminal interface in which the user
    chooses the actions the uploader should perform (menus, prompts, status
    display), also without any graphical interface.

Scope now: do NOT implement the CLI, argument parsing, a terminal interface
or any CLI-related dependencies. The only requirement is that adding them
later means adding new inbound adapter(s) without changing the core. All
rules of the previous section (port completeness, UI-neutral use cases,
events for several listeners, concurrency, separate model types, stable
results and error codes, security rules, Maven module split) apply to the CLI
as well. In addition:

1. Same ports: the CLI uses the existing inbound ports and offers nothing
   that the ports do not. The CLI is meant to offer as much of the
   application's functionality as possible, so every function of the
   application must be reachable through an inbound port (see rule 1 of the
   previous section). Which commands exist and their syntax are decided later.
2. UI-independent startup: starting the application must be separable from
   starting the desktop UI.
   - Introduce a "run mode" concept (desktop now; later automated CLI,
     interactive CLI, and possibly a background mode without any interface).
     The run mode decides which inbound adapters are started.
   - Starting the Spring context must not initialize Swing or JavaFX and must
     not need a display. The desktop UI adapter starts only in desktop mode.
   - The main entry point passes all command line arguments through to the
     application. Do not assume that the app always starts with a window.
   - Test: start the full application context (with fake outbound adapters)
     in a headless environment (java.awt.headless=true, no display) and prove
     that it works and that use cases can be called.
3. One-shot and long-running use: the use cases must work both for single
   operations that return a result (for example queue one file, retry one
   entry, show the queue) and for the long-running upload routine. The upload
   routine can be started, stopped, asked for its state, and asked to finish
   the current work and then stop by itself, so automated runs can end on
   their own. Starting an already running routine is a harmless no-op that
   returns the current state.
4. Clean shutdown: stopping the process (Ctrl+C, termination signals) stops
   watchers and uploads cleanly and leaves the queue and upload state
   consistent and resumable (see the resume requirements). Describe how this
   is done.
5. Results and exit codes: results and error codes (see the previous
   section) are stable and grouped into categories (for example success,
   invalid input, not found, needs attention, authorization required, quota,
   temporary failure, internal error), so an adapter can map them to exit
   codes later. Do not define exit codes now. Transfer objects are
   serializable, so a CLI can print machine-readable output (for example
   JSON) later.
6. No console access in the core: the core and the ports never use standard
   input/output/error or terminal libraries. Anything that needs a person is
   modeled as state plus explicit command, as before.
7. Logging: configure logging per run mode. Logs must be able to go to a file
   or to standard error and must never mix into the standard output of an
   automated run.
8. Texts: all CLI texts (help, prompts, messages) will use the same message
   keys and ResourceBundles as the UI. Note the terminal encoding on Windows
   (German umlauts) as something to verify later. No hardcoded texts.
9. Progress and events: progress events can arrive very often. Provide a way
   for subscribers to receive throttled progress updates (for example at most
   N per second), so a terminal or a web client can follow without being
   flooded. The CLI must work with the same event port and snapshot query as
   the desktop UI.
10. Secrets and arguments: secrets (tokens, client secrets, passwords) must
    never be passed as command line arguments, because arguments are visible
    in process lists and shell history. Note this in the design and propose
    alternatives for later (prompt, environment variable, protected file).
    Configuration given by arguments overrides the configuration file for
    that run only and is not saved unless explicitly requested.
11. Several processes at once: a CLI run may happen while the desktop app is
    open, or two CLI runs may overlap. Make sure the database stays safe with
    several processes (for SQLite: WAL mode, busy timeout, short
    transactions), and that two instances cannot run the AutoUploader or the
    upload routine for the same configuration at the same time (a guard
    enforced in one place). This includes not resuming the same interrupted
    upload twice. Describe the design. List in your open questions whether a
    CLI run should work standalone or control an already running instance, and
    do not decide this.
12. Host machine interactions without a desktop: describe how the OAuth
    sign-in works when no browser or display is available (for example in an
    SSH session). Check Google's current options for desktop and limited-input
    clients, and list the decision as an open question. Taskbar progress and
    file dialogs are replaced by no-op or terminal-based adapters depending on
    the run mode.
13. Interactive mode: it is an additional inbound adapter that works on top
    of the same ports and events and contains no business logic of its own.
    It must detect when no terminal is attached and then fail with a clear
    message instead of hanging. Do not choose a CLI or terminal library now.
    In your design notes, list the kinds of libraries that would be needed
    (argument parsing, line editing and menus or full-screen terminal UI),
    state what to check (works in the jlink runtime, works on Windows, Linux
    and macOS terminals, maintained), and ask me before deciding.
14. Packaging: the launchers (run.bat, run.sh and the installers' launchers)
    must forward all command line arguments to the application. Check how a
    packaged Windows launcher can write to a console (a launcher created for
    the GUI usually has no console; for example jpackage offers a console
    launcher option) and whether a separate console launcher is needed. Do
    not implement the CLI launchers now, but do not block them.
15. Tests: add an architecture rule that forbids console and terminal types
    in the core and the ports, and include the display-less startup test
    described above.
16. Open questions to list (do not decide): whether a CLI run works
    standalone or controls a running instance, how the OAuth sign-in works
    without a browser, which terminal libraries to use, how the upload
    routine ends in automated runs (until the queue is empty, until stopped,
    or both), and which command line arguments the old C# app supported.

## Data storage
Replace the JSON files with a real database. The user can choose between two
databases, with the embedded one as the default.

- Embedded default: SQLite (single file, persistent). Use the sqlite-jdbc
  driver. Enable WAL mode and foreign key enforcement, and configure the
  connection pool for SQLite's single-writer behavior (for example, a small
  pool and a busy timeout).
- Alternative: PostgreSQL, typically run by the user through Docker. The app
  must NOT start Docker itself. It only needs connection settings (host, port,
  database, user, password), clear error messages when the connection fails,
  and a sample docker-compose.yml shipped with the project. Do not store the
  password in plain text if a reasonable alternative exists, and explain your
  choice.
- Database selection: the user chooses the database in a small configuration
  file (and optionally in a first-run UI). The choice is read at startup, and
  changing it requires a restart. Do not try to switch databases live.
- Migrations: use Flyway (community edition) with versioned SQL migrations.
  - Keep one migration folder per database vendor (for example
    db/migration/sqlite and db/migration/postgresql), selected automatically
    through Spring Boot's Flyway vendor location support. Both folders must
    produce an equivalent logical schema.
  - Keep the schema deliberately portable: simple types, no vendor-specific
    features, no stored procedures. Document any unavoidable differences.
  - Never edit a migration after it has been applied. Add a new one instead.
- Persistence layer: the core defines repository ports. A persistence adapter
  implements them. Propose and justify a data access technology that works
  well with both databases (for example Spring Data JDBC, jOOQ or JPA) and
  explain how it avoids dialect problems. Domain classes must not carry
  persistence annotations.
- Account scoping: repositories for account-owned data take the account
  identifier explicitly and filter by it. Provide no query that returns
  another account's data by accident.
- Upload resume state: the queue entries store the resume information
  described in the YouTube API access section (opaque resume handle,
  confirmed bytes, file fingerprint, timestamps). It is written in
  transactions so it survives a crash, and it is excluded from the JSON
  export.
- Secrets: OAuth tokens and other credentials are not stored in the database.
  They go through the credential store port described in the YouTube
  accounts section.
- File location: the SQLite database file must live in the user's application
  data directory, never next to the executable and never in a temp folder
  (for example %APPDATA% on Windows, ~/.local/share on Linux and
  ~/Library/Application Support on macOS). Make the paths configurable.
- Persistence checks: at startup, verify that a file-based database is in
  use. Add a test proving that data survives an application restart, to catch
  an accidental fallback to an in-memory database.
- Data safety: create an automatic backup of the SQLite file before every
  schema migration. Also provide an export of all user data to a
  human-readable JSON file as a fallback. Wrap related changes in
  transactions.
- Tests: run the same repository and migration tests against both SQLite
  (using a temporary file) and PostgreSQL (using Testcontainers). Also test
  migrating an empty database to the latest version on both.
- Open point: propose (but do not implement yet) how a user could move their
  data from the embedded database to PostgreSQL, and how existing data from
  the old JSON files could be imported (into the single default account).

## Internationalization (i18n)
The application is delivered in German only for now. It must be built so
that further languages (for example English and Spanish) can be added later
by adding translation files, with no code changes.

- Language of the product: German is the default and the only shipped
  language. All user-visible text is German at this stage.
- No hardcoded user-visible text anywhere: not in FXML, Kotlin code, dialogs,
  error messages, validation messages, notifications or tooltips.
- Message bundles: use Java ResourceBundles (.properties files, UTF-8) with a
  clear key convention (for example view.component.element, grouped by
  window/view or feature). German is the base bundle. Adding a language
  later means adding messages_<lang>.properties.
  - Avoid the ResourceBundle pitfall where the JVM's default locale is used
    as a fallback before the base bundle. Control the fallback behavior
    explicitly and explain how.
- FXML: use the %key syntax with the bundle passed to FXMLLoader. Dynamic
  text set from controllers uses the same bundle through a small
  MessageSource-style abstraction.
- Hexagonal rules for i18n:
  - The core must NOT produce user-facing text. Domain errors, validation
    results and status values are expressed as message keys/codes plus
    parameters. The UI adapter translates them.
  - The abstraction for resolving text lives in the inbound UI adapter. If
    other adapters need translated text (for example notifications), they
    get it through a port.
- Locale handling: keep the active locale in one place. Store the user's
  choice in the settings. Default to German until the user selects another
  language. Open question for me: whether the default should instead follow
  the operating system language. Do not decide this yourself; list it in
  your open questions. Changing the language may require a restart for now,
  but the design must not prevent live switching later. Explain what would
  be needed for live switching.
- Formatting: format dates, times, numbers, durations and file sizes with
  locale-aware APIs (java.time formatters, NumberFormat). Never build them
  with manual string concatenation.
- Sentences and plurals: never assemble sentences from fragments. Use
  placeholders so translators can reorder words. Handle plurals with
  MessageFormat (or ICU4J, only if you can justify the added dependency).
- Layout: do not rely on fixed widths for text. Controls must adapt to
  longer or shorter translations.
- Scripting: keep the script API (function names, parameters) language
  neutral and in English. Messages shown to users, such as script errors and
  built-in function descriptions, use message keys like all other UI text.
- Packaging: the trimmed jlink runtime must include the jdk.localedata module,
  otherwise German (and other non-English) formatting and locale data may be
  missing at runtime. Verify this in the packaged Windows, Linux and macOS
  builds. Also localize the .desktop file (Name[de] entries) and the Windows
  and macOS app metadata where possible.
- Quality checks (automated tests):
  - A test that fails if any translation key used in code or FXML is missing
    from the base bundle.
  - A test that fails if a non-base bundle is missing keys that the base
    bundle has, or has unused extra keys.
  - A check that flags FXML text attributes that are not translation keys.
  - A test that loads every FXML view with a test locale to prove that
    switching works. For that test only, provide a minimal English bundle or
    a pseudo-locale that visibly marks translated text.
- Provide a short contributor guide (a README section) that explains how to
  add a new language.

## Packaging and launching
Provide the build configuration and scripts for:
- Windows: an .exe that runs immediately, with an embedded Java runtime
  (jlink + jpackage).
- Linux: a .desktop file (and installable package if feasible) with an embedded
  runtime.
- macOS: an .app launcher with an embedded runtime, using whatever mechanism is
  correct for macOS.
- Run scripts: run.bat (Windows) and run.sh (Linux/macOS) that start the app
  using the INSTALLED Java, for development and as a fallback. They should
  check that a suitable Java version is installed and give a clear error if not.
  They must forward all command line arguments to the application.

Notes:
- jpackage can only build installers for the OS it runs on. Do not claim to
  produce a Windows .exe on Linux. Explain how to build each platform's
  artifact (for example a CI matrix on GitHub Actions) and provide that
  workflow. The matrix must also run the unit tests and the directory
  monitoring integration tests on all three operating systems.
- Build outputs (jlink runtimes, installers, executables) are never committed
  to git.
- Verify that the trimmed jlink runtime includes every module needed by Spring
  Boot, JavaFX (including FXML), Swing, the Kotlin scripting compiler, JDBC,
  the PostgreSQL driver, locale data (jdk.localedata), the Google API client
  libraries (including their HTTP and JSON dependencies), the credential store
  and any native access needed by the directory monitoring and the taskbar
  progress. Test this explicitly, because missing modules often fail only at
  runtime.
- Verify that the SQLite native library loads correctly in the packaged
  Windows, Linux and macOS builds, not just from the IDE.
- Verify FXML loading and JFXPanel embedding in the packaged Windows, Linux
  and macOS builds, not just from the IDE.
- Verify native directory monitoring, credential storage, taskbar progress,
  upload resume after a restart and the OAuth sign-in flow (including the
  local receiver for the redirect) in the packaged builds on all three
  operating systems.
- On Linux, the .desktop file (name and window class) must match what the
  taskbar progress adapter needs. Verify this.
- Check how Spring Boot packaging interacts with JavaFX (classpath versus
  module path) and choose a setup that works with jlink and jpackage. Explain
  the choice.
- Check how the launchers could support a later command line interface
  (argument forwarding, console output on Windows), as described in the CLI
  preparation section. Do not implement it now.

## Development method: step-by-step TDD
The whole application is built test-first, in small steps. This applies to
all code except where this section names an exception.

The cycle, for every single behavior:
1. RED: write ONE small failing test that describes the next behavior. Run it
   and confirm that it fails for the expected reason (an assertion about the
   missing behavior, not a compile error or a typo).
2. GREEN: write the simplest production code that makes the test pass, and
   nothing more than the test demands. Run the tests of the module and
   confirm that they all pass.
3. REFACTOR: with all tests green, clean up production code and test code
   (names, duplication, structure, architecture rules). Run all tests again.
   Never refactor while a test is red, and never mix refactoring with new
   behavior.
Then repeat. A cycle should take minutes. If a step feels big, split it into
smaller tests.

Rules:
- No production code without a failing test that demands it. Exceptions:
  build configuration, wiring and configuration without logic, FXML layout
  and resource bundle entries (these are covered by the automated checks in
  the i18n section and the FXML load tests), generated code, and throw-away
  spikes (see below).
- Never write tests in bulk after the code, and never have more than one
  failing test at a time. A written test LIST (plain behaviors, not code) can
  be prepared upfront.
- Never weaken, delete, skip or disable a test to reach green. Change a test
  only if the test itself was wrong or the requirement changed, and say so
  explicitly.
- Fix every bug test-first: write a failing test that reproduces it, then fix
  it.
- Double loop for each vertical slice: start with one failing acceptance test
  at the level of the inbound ports (with fake outbound adapters) that
  describes the main behavior of the slice. Then drive the implementation
  through smaller unit tests until the acceptance test passes.
- Walking skeleton: the first slice is the project and build skeleton with
  one trivial behavior driven through an inbound port, the architecture
  tests active from day one (each rule introduced with a red test first),
  the unit tests running in CI on all three operating systems, and the
  packaging pipeline stubbed. Everything later builds on it.

Test design:
- Fast, deterministic and independent. Core and application tests run in
  milliseconds with no real I/O, no network and no sleeping. Time comes from
  an injectable clock, background work from controllable executors or
  schedulers, randomness is injected. Never use Thread.sleep to wait for
  something. A flaky test is a bug that gets fixed immediately, not retried.
- Test doubles: prefer hand-written fakes of the ports (in-memory
  repositories, fake upload port, fake DirectoryChangeSource, fake clock,
  fake TaskbarProgress, fake credential store) over mocking frameworks. Use a
  mocking framework only where a fake is impractical, and justify it.
- Contract tests: every port with more than one implementation (for example
  fake and real) has an abstract contract test suite that all implementations
  must pass, including the fakes. This keeps the fakes honest.
- Behavior over implementation: test through public interfaces. One behavior
  per test, Arrange-Act-Assert, and names that describe the behavior (for
  example "restartsUploadFromBeginningWhenFileChangedSinceInterruption"). The
  tests are the readable specification.
- Characterization of the old app: where the C# source defines behavior
  (resume, template selection, file readiness, which information scripts
  receive), first write tests that capture that behavior, with examples
  derived from the source, and mark them as ported behavior. Flag every
  deliberate difference.
- Test pyramid: many unit tests, fewer integration tests (a real SQLite
  temporary file, PostgreSQL through Testcontainers, real temporary
  directories, a local stub HTTP server), very few end-to-end and packaging
  checks. Separate fast unit tests from slower integration tests in the
  Maven build (for example Surefire for unit tests and Failsafe or a profile
  for integration tests), so the unit suite runs in seconds. Document the
  commands.

Where TDD needs adaptation (do not skip the discipline, adapt the technique):
- Native and OS-specific code (directory watching adapters, taskbar adapters,
  the credential store, the OAuth loopback receiver, JFXPanel embedding,
  packaging): keep these adapters thin and put all decisions into
  core classes that are test-driven with fakes. Test the adapters test-first
  through the contract tests and integration tests wherever an automated test
  is possible. What cannot be automated goes onto a manual verification
  checklist in the README, and you say so explicitly.
- Spikes: if a real technical unknown has to be explored first (for example
  how the JDK WatchService behaves on macOS, how Kotlin scripting is hosted,
  how the Google library handles stored resumable sessions, JFXPanel with
  Spring), you may write a short throw-away spike. Label it clearly, keep it
  out of the main source tree, discard it afterwards, and implement the real
  thing test-first with what you learned. Report the outcome of each spike in
  the slice summary. Spikes are never committed to the main history (keep them
  in an uncommitted scratch directory, or on a separate branch that is not
  merged).
- UI: keep controllers thin. Presentation logic lives in view models and is
  test-driven without JavaFX where possible. Use TestFX for key interactions
  and a load test for every FXML view.
- Scripting: drive the script runtime port test-first (script definition,
  helper functions, timeouts, compile errors, caching, failing scripts).
- Persistence and migrations: test-first against SQLite and PostgreSQL, with
  the same tests on both.

Working agreement for every slice:
1. Write the test list for the slice first (behaviors, edge cases and error
   cases derived from the requirements in this prompt, including the resume
   cases where relevant) and show it to me before coding. Add items to the
   list as you discover them. Raise open questions at this point.
2. Work through the list with red-green-refactor, one test at a time.
3. A slice is done only when all unit, integration, architecture and i18n
   tests pass, no test is disabled, the README is updated, and the work is
   committed and merged as described in the Step-by-step delivery and git
   history section.
4. Report at the end of each slice: the final test list with status, the
   order in which you wrote the tests, the refactorings you did, the
   spikes (if any), the commands to run the unit and integration tests, and
   line and branch coverage of the core for information only. Do not write
   tests merely to raise a coverage number.
5. Honesty: report only test results that you actually ran. If you cannot
   execute commands in your environment, say so explicitly, still write the
   test before the production code in your output, and tell me which commands
   to run and which result to expect. Never claim that a test passed or
   failed without having seen it run.
6. Commit as you go, exactly as described in the Step-by-step delivery and git
   history section.

## Step-by-step delivery and git history
The application is built up slowly, in small steps, and the git history tells
that story. I want to follow along and review it step by step.

Repository:
- The new application lives in its own, new git repository (a new directory,
  separate from the C# source). Never modify the C# source and never copy it
  into the new repository. Create the repository as part of the first slice
  (the walking skeleton), after I have approved the plan.
- Before the first commit, check that git is installed and that a user name and
  e-mail address are configured. If not, ask me. Do not invent an identity and
  do not change the global git configuration.
- Default branch: main.
- First commits (adapt as needed, and list the planned ones in the plan):
  repository setup (.gitignore, .gitattributes, README skeleton), then the
  Maven skeleton, then the first behavior of the walking skeleton, then the
  architecture tests one by one, then the CI workflow. Add a license file only
  after I have chosen a license. Ask me which license to use and do not choose
  one yourself.
- .gitignore covers build output (target/), IDE and operating system files,
  local configuration, database files (SQLite databases and backups), logs,
  jlink runtimes, installers and executables, and anything that contains
  secrets. .gitattributes fixes line endings so the repository works on
  Windows, Linux and macOS (for example LF for source files and shell scripts,
  CRLF for .bat files) and marks binary files.

Commits:
- Small and atomic: one logical change per commit. A commit is EITHER one
  red-green cycle (the test and the minimal production code that makes it
  pass) OR one refactoring OR one change to build, configuration, CI or
  documentation. Never mix these in one commit.
- Every commit leaves the repository in a working state: it compiles and all
  existing tests pass. Never commit a failing, skipped or disabled test (the
  red step is not committed on its own). I must be able to check out any
  commit, build it and run its tests.
- Commit as you go: after each green step or refactoring, not at the end of the
  slice. Never squash a slice into one big commit, and never hand me a slice as
  a single commit.
- Commit message format: an emoji, a type and a title, in English, and nothing
  else:
      <emoji> <type>: <title>
  - The emoji comes first and matches the type. Use exactly this mapping:
    ✨ feat, 🐛 fix, ✅ test, ♻️ refactor, 📦 build, 👷 ci, 📝 docs, 🔧 chore.
    The type is written as the plain lowercase word shown here.
  - There is NO scope: no parentheses, no area prefix. The title itself says
    what changed and, where the wording alone does not make it obvious, names
    the area (for example "resume interrupted upload from confirmed byte
    offset").
  - The title: imperative mood, starts with a lowercase letter, no trailing
    period. The whole first line, including the emoji and the type, is at most
    72 characters.
  - Example: ✨ feat: resume interrupted upload from confirmed byte offset
  - Additional details only if necessary: a short body after a blank line. Use
    it for the reason when it is not obvious, for behavior ported from the C#
    app (and every deliberate difference). Most commits need no body.
  - Nothing else: no scope, no footers or trailers of any kind (no issue
    references, no BREAKING CHANGE footer, no Co-authored-by or Signed-off-by
    lines, no tool or AI attribution), and no links.
- Before each commit, review what is staged (git status and git diff
  --staged). Only intended files, and no secrets (tokens, client secrets,
  passwords), database files, logs, generated artifacts or large binaries.
  Documentation changes, including README updates, go into the same commit as
  the change they describe.
- Commit only what you have actually verified: the tests must have run green
  before the commit (see the honesty rule).

Slices and branches:
- Each vertical slice is developed on its own short-lived branch named
  slice/<number>-<name> (for example slice/01-walking-skeleton), created from
  main. The main branch always builds and passes all tests.
- When a slice is done (see the definition of done in the working agreement),
  merge it into main WITHOUT squashing, so the individual commits stay in the
  history (a merge commit is fine). Tag main with slice-<number>-<name>.
- Never rewrite history that I have already seen. No force pushes, no rebasing
  of merged commits, no git reset --hard or other destructive commands on
  work I have seen, unless I ask. Tidying your own local, not yet merged
  commits of the current slice (for example fixing a typo in a message) is
  allowed.
- Do not create remotes, push or publish anything. I will do that myself.

Pace and checkpoints:
- Work step by step and stop at these checkpoints: (1) the plan (step 1 of How
  to work), (2) the test list at the start of each slice, (3) the end of each
  slice. At the end of a slice show me: the commits of the slice (git log
  --oneline for the slice branch), a short summary of the changes (git diff
  --stat against main), and the test report from the working agreement. Then
  WAIT for my go-ahead before starting the next slice. (I can tell you to
  continue without waiting.)
- Do not work on several slices at once, and do not jump ahead to features of
  later slices.

If you cannot run git:
- If your environment cannot run git commands, say so at the start. Then
  deliver each step as an ordered list of commits: the commit message, the
  files with their content for that commit, and the git commands I should run,
  in the order in which they would be committed. Never claim that a commit
  was made when it was not.

## Testing
- All tests are written test-first, as described in the Development method
  section. Write unit tests for the core and for adapters. Compare behavior
  against the C# version where possible.
- Add UI tests for key FXML views and components (for example with TestFX).
- Add architecture tests that forbid controllers from depending on anything
  except inbound ports and view models, and the core from depending on any
  framework, persistence, YouTube library, credential storage, file watching,
  console/terminal or UI classes. Also add a test or rule that forbids static
  or global holders of the current account.
- Multi-account readiness tests: although the UI supports one account, the
  core and persistence tests must use TWO fake accounts to prove that
  templates, queue entries and history are separated per account, that
  uploads are routed to the owner of the selected template, that repositories
  never return another account's data, and that a failure in one account does
  not affect the other.
- YouTube adapter tests as described in the YouTube API access section,
  including the resume cases. No test in the normal build may call the real
  YouTube API.
- Core tests for the resume flow with a fake upload port and a persisted
  queue: restart between chunks, changed file, expired session, and an upload
  that finished but whose result was lost.
- Directory monitoring and safety rescan tests as described in the
  AutoUploader section.
- Taskbar progress tests as described in the Taskbar progress section.
- Headless adapter test and display-less startup test as described in the
  sections on preparing for a web frontend, a remote API and a command line
  interface.

## How to work
1. First, DO NOT write application code and do not create the repository yet.
   Read the C# source and produce:
   - an inventory of features, classes and external dependencies,
   - an inventory of all YouTube API operations the old app performs through
     its hand-written HTTP code (endpoints, methods, fields, scopes, retry
     and error handling, quota-saving tricks, workarounds), with the
     corresponding call in Google's client library for each, and a list of
     anything the library does not cover,
   - a description of how the old app resumes uploads: what it stores and
     where, when it resumes (network failure, pause, restart), how it detects
     changed files and expired sessions, how it avoids duplicate videos, and
     its known problems,
   - a description of how the old AutoUploader and directory monitoring work:
     which Windows mechanism is used, which events and filters, how videos
     are recognized, how write access is checked, how duplicates are avoided,
     whether it also rescans directories periodically, what happens on
     errors, and which information scripts receive about a file,
   - a description of how the old app handles the YouTube account: the
     authorization flow, where tokens are stored, how expiry and errors are
     handled, and how templates currently relate to the account,
   - a description of how a template is chosen for a file today (if at all),
   - a description of how the old app shows progress in the taskbar, if it
     does,
   - any command line arguments, startup parameters or unattended modes that
     the old app supports,
   - a list of all existing windows, dialogs and reusable UI parts of the C#
     app, with a proposed FXML view/controller or custom component for each,
   - a table of every function the UI triggers, with the inbound port that
     should serve it (to prove the core is UI-independent),
   - an inventory of all data the app currently stores in JSON files, with a
     proposed relational schema for it (including accounts, templates,
     AutoUploader entries, the record of processed files and the upload
     resume state),
   - an inventory of all user-visible German texts in the C# app (including
     resource files and hardcoded strings), with a proposed key scheme for
     the message bundle,
   - a mapping of .NET libraries and APIs to JVM equivalents,
   - a proposed package/module structure following the hexagonal layout,
     including the proposed Maven module split and the run mode concept,
   - a test strategy: which kinds of tests and tools per module, how unit and
     integration tests are separated in Maven, and a first draft of the test
     lists for the walking skeleton and the next two slices,
   - a git plan: the repository layout, the proposed contents of .gitignore
     and .gitattributes, the branch and tag names for the first slices, the
     first ten or so planned commits of the walking skeleton with their
     messages (in the commit message format above), and the question which
     license I want (do not choose one),
   - a list of risks and open questions (including those for the web
     frontend, remote API and command line interface preparation, and the
     safety rescan questions).
2. Wait for my feedback on that plan.
3. Then implement in small vertical slices, using step-by-step TDD and the git
   workflow described above (for example: walking skeleton with build and CI,
   domain model including accounts, database and migrations, i18n
   infrastructure, YouTube authorization and credential store, YouTube upload
   adapter including resume, script runtime, template selection, directory
   monitoring and AutoUploader including the safety rescan, UI, taskbar
   progress). Start each slice with its test list. Commit after every green
   step and every refactoring. After each slice, report as described in the
   working agreement and the checkpoints, explain how to run and test it, and
   wait for my go-ahead.

## Constraints
- Do not copy C# idioms blindly. Write idiomatic Kotlin (null safety, data
  classes, coroutines where they help).
- Keep third-party dependencies minimal and justify each one.
- Do not invent details about the C# app. If something is not in the source,
  ask.
- Keep secrets (API keys, OAuth client secrets, OAuth tokens, database
  passwords) out of the code and out of version control.
- No production code without a failing test first, and no test results
  reported that you did not actually see (see the Development method
  section).
- Build the application up step by step in small, verified, atomic commits,
  as described in the Step-by-step delivery and git history section. Never
  commit a broken build, never rewrite history I have seen, and never push.

## Out of scope for now
- Automatic migration of users' existing C# scripts.
- Server deployment.
- Actual translations other than German.
- A user interface for managing multiple accounts, switching accounts, or
  scheduling uploads across several accounts (only the readiness described
  above is in scope).
- Application-level user management (logins, roles, permissions).
- New YouTube features that the old app did not have.
- The web server, the HTTP API, the web frontend and remote control between
  uploaders. Only the preparation described in the section on preparing for
  them is in scope.
- The command line interface (automated and interactive mode), including
  argument parsing, terminal libraries and CLI launchers. Only the
  preparation described in the CLI preparation section is in scope.
- Creating remote repositories, pushing, publishing releases or setting up
  hosting. Only the local git history and the CI workflow files are in scope.