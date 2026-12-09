# Progress
Last session: 2026-12-10, step D3 Export and settings done, merged, tagged
step-D3. Next open step: E1 Kotlin script runtime.
D3 built: three settings ports (AutoUploader, Updater, PlaylistService) on
app_setting with fallback to defaults plus a warning (Q77, Q78); ExportPort
with permission EXPORT_DATA, every account plus settings, no resume data or
caches (Q79, Q80); new module stfu-adapter-export with Jackson 3, temp file
plus move; docs/analysis/10 holds the import and move proposals (Q82).
Assumptions to confirm: Q81 "jackson 3" was read as option (a), the new
module; nextUploadSuggestion is exported as local ISO text without a zone
(it is stored without one).
Menu entry and file dialog for the export come with the F views.
Last run: mvn clean verify green: 491 core, 81 persistence, 5 export, 21 app
unit tests; 63 persistence and 22 app ITs; none skipped.
