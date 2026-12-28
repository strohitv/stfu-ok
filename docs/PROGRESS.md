# Progress
Last session: 2026-12-28: AC5, BUG1, BUG1a, BUG1b, CS3, CS4 and CS5 done (tags up to step-CS5).
CS5 (DEC Q372 a): HostBuild compiles the host from the module's resources with the csc.exe of .NET Framework into
<app data>/legacy-csharp/ (again when the source's SHA-256 changes; failure = DOTNET). FolderLegacyCSharpRuntime:
points 1-5 on files, then LegacyCSharpHost.check (30 s); open = one host per video, assembly warnings logged, failed
start = session of runtime errors. HostSession: Q84 timeout ends the host, "the C# host ended", closed. Wired in
LegacyCSharpConfiguration. Windows ITs: runtime, session, ScriptPort contract (21 host tests in all).
Red steps of CS5 ran on throw-away branches red/CS5-4 ... red/CS5-8 (pushed, never merged; delete with the owner's OK).
OWNER: BUG1b item 7 and BUG1a item 9 by hand (Plasma).
Next: CS6 (UI: checkbox, folder setting, red message, C# standard functions tab; Gate: test list).
Order (owner 2026-12-28): CS, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs for Windows are from before K2; rebuild them for AC5b (swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
