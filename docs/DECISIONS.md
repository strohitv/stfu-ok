# Decisions (owner's answers; they override docs/spec)

## Decided before the project started
- The C# source is copied to legacy-csharp/ (git-ignored, read-only,
  credentials redacted).
- The repository is created by the owner. Opus never pushes.
- Resuming uploads and taskbar progress are part of version 1.
- Safety rescan during native directory monitoring is part of version 1.
- Remote script editing is not designed now.
- The CLI will later offer as much as possible, only via the inbound ports.
- Commit format: <type>: <emoji> <title> plus optional body (details in CLAUDE.md).
- Maven coordinates and root package come from the generated skeleton: groupId ink.stroh, artifactId stfu-ok, package ink.stroh.stfuok.
- Target JDK: Java 25 (LTS). The Foreign Function & Memory API is final there.

## Scope of version 1
- All base features of the old app are in version 1, ported so that they run
  on Windows, macOS and Linux, unless listed below.
- Dropped: Twitter integration (no Twitter anymore).
- Design only, no adapter and no UI yet: the external playlist service. The
  option stays open through a port and a disabled pipeline step.
- Included in version 1: the Updater (Automatic Update), see QL8 below.
- Naming: always call it "Updater" or "Automatic Update" (in code, texts,
  docs and commits). Never "auto-updater", to avoid confusion with the
  AutoUploader, which is the main upload feature of the app.

## Answers to open questions
- QL1 Template syntax: YES. Keep <field> placeholders and <<< ... >>> code
  blocks. The code inside the blocks is Kotlin.
- QL2 Extra assemblies referenced by scripts: YES. Support extra JARs that the
  user lists, in version 1.
- QL3 Publish scheduling (weekday/time slots, skip days, start dates): YES,
  version 1.
- QL4 Move after upload and the underscore-ignore convention: keep both.
- QL5 YouTube playlists and add-to-playlist: YES. External playlist service:
  keep the option, do not implement it now.
- QL6 Twitter: dropped.
- QL7 Notifications: desktop notifications YES. Mail through the Gmail API the
  same way as the old app (sent with the user's own Google account).
- QL8 Updater (Automatic Update): YES, version 1, like all base features. It
  works on Windows, macOS and Linux. Where releases come from, how the
  update is installed per OS and how downloads are verified are open
  questions for step A9.
- QL9 End actions (shutdown) and wait-for-programs: YES, ported so they work on
  Windows, macOS and Linux.
- QL10 Upload bandwidth limit: YES, version 1.
- QL11 StandardUploader: it was an alternative to the AutoUploader. YES,
  available in version 1 (how it is packaged is decided in step A2/A9).
- QL12 Duplicate definition: path plus archive for now.
- QL13 Template selection: same as the C# app (closest matching directory,
  default template if none matches).
- QL14 Script errors: NO "needs attention". The result is empty, and the
  problem is written to the log with an explanation.
- QL15 Upload as a pipeline of steps with per-step retry and states: YES.
- QL16 Script editor with syntax highlighting: YES, version 1.
- Q1 StandardUploader (asked in A1): the legacy StandardUploader is a
  non-working stub. The manual add-videos queue of the main app is enough;
  there is no separate StandardUploader window, mode or launcher. This
  settles QL11.

## Overrides to docs/spec
- spec/07 "Template selection": the rule is now fixed (QL13). The questions
  about candidate templates and "no template fits" are answered: one template
  per directory configuration, closest matching directory wins, empty default
  template when none matches. A directory has exactly one template.
- spec/07 "Duplicate protection": path plus archive (QL12). Size and
  modification time are not part of the definition for now. The resume
  fingerprint check in spec/05 stays.
- spec/07 "Metadata via scripts": a failing script or a timeout gives an empty
  result for that field and a log entry that explains the problem (QL14). It
  must still never crash or stop the watcher. The queue entry is not marked as
  needing attention for this.
- spec/04 "Scripting": the scripting scope is larger, see docs/V1-ADDENDUM.md
  (placeholders, preparation and cleanup scripts, extra JARs, built-in
  functions, planned videos, editor).
- docs/V1-ADDENDUM.md section 9 "Manual upload mode": replaced by Q1. Manual
  upload is the add-videos dialog and queue of the main app; A9 does not
  need to propose a separate mode or launcher.
- Features that the spec does not mention are described in docs/V1-ADDENDUM.md.
