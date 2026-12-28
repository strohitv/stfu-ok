# Progress
Last session: 2026-12-28: AC5, BUG1, BUG1a, BUG1b, CS3 and CS4 done (tags step-AC5 ... step-CS3, step-CS4).
CS4: the .NET host stfu-adapter-legacy-csharp/src/main/csharp/LegacyCSharpHost.cs (C# 5, csc.exe of .NET Framework,
Roslyn from <folder>\lib by reflection), line protocol with Base64 texts (session/check modes), Kotlin client
LegacyCSharpHost (check, start -> HostSession : ScriptSession). LegacyCSharpHostIT (Windows only, 11 tests) builds
the host, downloads the six pinned Roslyn 1.3.2 NuGet packages, uses a stand-in automation DLL; runs in ci.yml's
Windows job and in csharp-host.yml. Red steps ran on throw-away branches red/CS4-* (pushed, never merged).
OWNER: may I delete the remote branches red/CS4-2, -2b, -3 ... -11? BUG1b item 7 and BUG1a item 9 by hand (Plasma).
Next: CS5 (the C# adapter: ScriptPort on the client, one host per video, timeouts, contract; Gate: test list).
Order (owner 2026-12-28): CS, TI, MG, YT without YT4 (AC5b at its end), G, YT4, LR, H.
Test JARs for Windows are from before K2; rebuild them for AC5b (swap the Windows JavaFX JARs into the boot JARs).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
