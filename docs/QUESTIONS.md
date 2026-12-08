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
- [ ] Q1 (A2) The legacy StandardUploader is an unfinished stub: it is not in
  STFU.sln, does not compile (uses a missing AddAccountForm), throws
  NotImplementedException and cannot add videos (docs/analysis/01-features.md
  section 1). Manual uploads already exist in the AutoUploader (green "+"
  button, AddVideosForm). What does "StandardUploader in version 1" (QL11)
  mean? Options: (a) the manual add-videos queue of the main app is enough,
  no separate StandardUploader; (b) a separate simple upload window or run
  mode built on the same core (scope to define, since the legacy has no
  working feature set to port); (c) other.
