# Progress
Last session: 2026-12-28: AC5, BUG1, BUG1a, BUG1b and CS3 done (tags step-AC5, step-BUG1, step-BUG1a, step-BUG1b, step-CS3).
CS3: Template.legacyCSharp (V16, only through updateScripts/EDIT_SCRIPTS, exported); the folder in app_setting
legacyCSharp.folder via LegacyCSharpSupportPort (folder READ, saveFolder EDIT_SCRIPTS, requirements READ);
new module stfu-adapter-legacy-csharp (FolderLegacyCSharpRuntime: Windows, folder, exe, Roslyn DLLs, standard
functions DLL, then DOTNET "no host in this build" until CS5); TemplateEvaluator runs flagged templates on the C#
session or, when not met, runs nothing (every block "") with one warning. Wiring: LegacyCSharpConfiguration.
OWNER: BUG1b item 7 by hand (right-click menu in both programs); BUG1a item 9 (control icon, plasmashell --replace).
Next: CS4 (the .NET host, Gate: test list; DEC Q369: csc.exe of .NET Framework, Roslyn by reflection).
Order (owner 2026-12-28): CS, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs for Windows are from before K2; rebuild them for AC5b (a clean build deletes them; swap the Windows JavaFX
JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
