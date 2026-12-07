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

