# Open questions
Format: - [ ] Q<n> (step) question. Options: ...
The owner answers in docs/DECISIONS.md and ticks the question here.

- [x] QL1 Template syntax: keep <field> and <<< >>> with Kotlin blocks? Response: YES
- [x] QL2 Extra assemblies referenced by scripts: support extra JARs? Response: YES, all base features should be availalbe in v1
- [x] QL3 Publish scheduling (weekday/time slots, skip days, start dates)? Response: YES, all base features should be availalbe in v1
- [x] QL4 Move after upload and underscore-ignore convention?  Response: keep both
- [x] QL5 YouTube playlists and add-to-playlist? [yes]. External playlist service? Response: Keep the option but we won't do it for now
- [x] QL6 Twitter account link (no posting found)? Response: No Twitter anymore
- [x] QL7 Notifications: desktop? [yes]. Mail via Gmail API (extra Google permission)? Response: keep the same way as in v1
- [x] QL8 Auto-updater? Response: YES, all base features should be availalbe in v1. Don't call it that because of potential confusion with AutoUploader, the main upload feature of the app. Only "Updater" or "Automatic Update" is better.
- [x] QL9 End actions (shutdown) and wait-for-programs? Response: port so that it runs on all regular OSes (Windows, macOS, Linux).
- [x] QL10 Upload bandwidth limit? Response: YES, all base features should be availalbe in v1
- [x] QL11 StandardUploader as separate app?  Response: This was an alternative to the AutoUploader. YES, all base features should be availalbe in v1
- [x] QL12 Duplicate definition:  Response: Path + Archive for now
- [x] QL13 Template selection = closest matching directory, default template if none? Response: Same as C# app
- [x] QL14 Script errors: mark entry as needing attention instead of an empty result? Response: No, empty result + some kind of logging, explaining the issue
- [x] QL15 Upload as a pipeline of steps with per-step retry and states? Response: YES, all base features should be availalbe in v1
- [x] QL16 Script editor with syntax highlighting? Response: YES, all base features should be availalbe in v1
- [x] Q1 (A2) The legacy StandardUploader is an unfinished stub: it is not in
  STFU.sln, does not compile (uses a missing AddAccountForm), throws
  NotImplementedException and cannot add videos (docs/analysis/01-features.md
  section 1). Manual uploads already exist in the AutoUploader (green "+"
  button, AddVideosForm). What does "StandardUploader in version 1" (QL11)
  mean? Response: the manual add-videos queue of the main app is enough,
  no separate StandardUploader
## Open questions from A9 (docs/analysis/09-architecture.md)
StandardUploader packaging is settled by Q1 (no separate StandardUploader).

- [ ] Q2 (A9) Account versus channel (spec/06 rule 9). The old app uses the
  YouTube channel id as the account id (channels.list mine=true, first
  channel). One Google sign-in can manage several channels (brand accounts);
  the API uploads to the channel the user picked during consent. Options:
  (a) an account in the app = one channel (store channel id; a second
  channel = a second sign-in); (b) an account = one Google identity with a
  channel chosen per template (needs channel selection, not in the old app).
  Proposal: (a).
- [ ] Q3 (A9, spec/12) Default UI language: (a) always German until the user
  picks another language; (b) follow the OS language when a bundle exists,
  else German.
- [ ] Q4 (A9, spec/09 rule 12, spec/10 rule 12) OAuth sign-in without a
  browser on the machine (SSH, remote control, CLI). Options: (a) sign-in
  only on the host with a browser (desktop), other modes report
  "authorization required"; (b) print the auth URL and let the user paste
  the redirect URL from another machine's browser (loopback still
  required by Google); (c) Google's device flow, only if its allowed scopes
  cover YouTube upload and gmail.send (to verify). Also: may the OAuth
  loopback receiver bring an embedded HTTP server dependency (the library's
  receiver may use Jetty), or should we use the JDK's built-in
  com.sun.net.httpserver?
- [ ] Q5 (A9) License of the new project (the old repository was public; no
  LICENSE is planned until DECISIONS.md names one). Options: (a) none for
  now (all rights reserved); (b) an open-source license you name (for
  example MIT, Apache-2.0, GPL-3.0); note the license compatibility of the
  chosen libraries (RichTextFX BSD-2, Google libraries Apache-2.0, ...).
- [ ] Q6 (A9, spec/09 rule 10) Remote file browsing for a later web/remote
  client: (a) no browsing, paths typed by hand; (b) browsing limited to the
  configured watch directories and their subfolders; (c) browsing limited to
  a list of allowed roots set on the host.
- [ ] Q7 (A9, spec/04, ADD 1) Script sandboxing on JDK 25 (no Security
  Manager): (a) trusted code in process with timeout and no credentials
  reachable (proposal for v1); (b) separate script-runner process killed on
  timeout; (c) restricted script definition (limits normal use).
- [ ] Q8 (A9, spec/10 rule 11 and 16) CLI later: should a CLI run work
  standalone (own process, instance guard refuses a second upload routine)
  or control an already running instance (needs a local control channel)?
  And how does the upload routine end in automated runs: when the queue is
  empty, only when stopped, or both (an option per run)?
- [ ] Q9 (A9, spec/07) Native directory watching on macOS: the JDK's
  WatchService polls there. Options: (a) library io.methvin:directory-watcher
  (JNA + FSEvents, adds JNA); (b) own FSEvents binding with the FFM API (no
  new dependency, more work); (c) accept polling on macOS (spec says do not
  poll where a native mechanism exists, so this would be a spec change).
  Proposal: (a) if its maintenance looks fine in B-steps, else (b).
- [ ] Q10 (A9, ADD 10, QL8) Updater: release source ((a) GitHub Releases,
  (b) own HTTPS server with a JSON manifest, (c) the old Google Drive
  folder with an API key outside the repository); download verification
  ((a) SHA-256 over HTTPS only, (b) plus a detached signature with a key
  built into the app, for example minisign); install approach per OS
  ((a) portable app-image/zip with a helper that swaps folders and rolls
  back, (b) jpackage installers that the OS upgrades, (c) per OS: Windows
  installer, macOS app bundle, Linux "notify and link" only). The choice
  must fit the packaging (spec/13).
- [ ] Q11 (A9, spec/06 rule 4) Credential store: (a) a keyring library
  (for example java-keyring: Windows Credential Manager, macOS Keychain,
  Linux Secret Service; check maintenance) plus an encrypted-file fallback;
  (b) own FFM bindings for the three OS APIs plus the fallback; and for the
  fallback: key from a user-chosen master password, or a machine-bound key
  (weaker, no prompt)?
- [ ] Q12 (A9, ADD 1, ADD 5, ADD 7) New dependencies that need your OK:
  script editor ((a) RichTextFX CodeArea + own Kotlin highlighter, (b) the
  incubating JavaFX richtext CodeArea, (c) a WebView-based editor; proposal
  (a)); MIME mail building ((a) Jakarta Mail / Angus, (b) small own MIME
  writer); WebP thumbnails in the UI ((a) TwelveMonkeys ImageIO plugin,
  (b) no WebP preview).
- [ ] Q13 (A9, spec/08) Linux taskbar progress (Unity LauncherAPI over the
  session D-Bus): (a) a D-Bus library (for example dbus-java), (b) FFM to
  libdbus/sd-bus, (c) call an external tool (gdbus), (d) no Linux taskbar
  progress (no-op). The launcher entry must match the .desktop file.
- [ ] Q14 (A9, ADD 8) "Wait for programs": select by process id as in the
  old app (a restarted program is not watched), or by executable name/path
  (also catches restarts; a change in behavior)?
- [ ] Q15 (A9, spec/11) Importing old templates: the C# scripts and
  <<< >>> blocks will not run as Kotlin. Options: (a) import the text
  unchanged, mark the template "needs conversion" and keep it out of
  AutoUploader use until the user saves it; (b) import and comment out the
  code blocks; (c) do not import scripts.
- [ ] Q16 (A9, spec/07) Safety rescan misses: when rescans repeatedly find
  files that no event reported, should the directory switch to polling?
  Options: (a) never, only warn and count; (b) after N misses in a time
  window (N and window as settings or constants); (c) ask the user in the
  UI.
- [ ] Q17 (A9, spec/09 rule 11) Remote control between uploaders (later):
  what may one uploader do on another (view the queue, add jobs, start/stop
  the routine, transfer video files)? How do uploaders find and pair with
  each other (manual address, mDNS, pairing code)? Where do the video files
  live (only on the controlled machine, or transferred)?
- [ ] Q18 (A9, spec/10 rule 13) Terminal libraries for the later CLI
  (argument parsing, line editing/menus or full-screen UI): to be chosen
  when the CLI is planned; criteria: works in the jlink runtime, on Windows,
  Linux and macOS terminals, maintained. OK to postpone until then?
- [ ] Q19 (A9, 08 2.3) Help menu and release notes: which help links stay
  (forum threads, Discord, download page, tutorial playlist, privacy policy;
  the Twitter link goes)? Release notes format: (a) Markdown or HTML per
  language shipped with each release, (b) keep RTF (needs an RTF renderer in
  JavaFX).
- [ ] Q20 (A9, 03 2.4) OAuth scopes: keep the old broad `youtube` scope
  (plus optional `gmail.send`), or request a narrower set (for example
  `youtube.upload` plus what thumbnails, playlists and video updates need)?
  Both are "sensitive" scopes for Google's app verification.

- [ ] Q21 (B1) B1 "Depends: A9 and its questions answered", but Q2-Q20 are
  open, so B1 is marked [!]. Which step needs which answer (from
  docs/analysis/09-architecture.md): Q5 license: B1 (only the LICENSE item,
  which is skipped while no license is named); Q2 account vs channel: C1,
  E3; Q3 language default: F1/D3; Q4, Q20 sign-in and scopes: E3; Q7
  sandbox: C10/E1; Q9 macOS watching: E10; Q10 Updater: C18/E13; Q11
  credential store: E2; Q12 dependencies: E6, E7, F5; Q13 Linux taskbar:
  E11; Q14 process selection: C13/E12; Q15 import of old templates: D3 or
  a later import step; Q16 rescan misses: C6; Q19 help links and release
  notes: C18/F11/F12; Q6, Q8, Q17, Q18: later versions (CLI, remote), no v1
  step. Options: (a) answer all of Q2-Q20 first, as the plan says; (b)
  change B1's dependency to "A9" and let each later step depend on its own
  questions (I would add them to the Depends lines in PLAN.md); (c) answer
  Q5 now and start B1, the rest later.
