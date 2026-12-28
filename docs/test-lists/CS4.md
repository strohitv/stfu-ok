# CS4 The .NET host: test list (DEC X12, Q356-Q358, Q361, Q364, Q369; analysis/17 P2, P3, section 6)

## Proposals
- P1 Scope:
  - the host program in C#;
  - its line protocol over standard input and output;
  - a small Kotlin client of that protocol in `stfu-adapter-legacy-csharp` (start a host, send, read, end it);
  - the host's tests on the Windows CI job.
  CS5 builds the ScriptPort on the client: one host per video, timeouts, the ScriptPort contract (which Q369 names as
  the host's tests), and requirement 6 in `FolderLegacyCSharpRuntime`. CS4 changes nothing in the core or the app.
- P2 The host:
  - a .NET Framework 4.8 console program (Q358): source in `stfu-adapter-legacy-csharp/src/main/csharp/`, C# 5 only
    (no string interpolation, no `?.`), built with the `csc.exe` that comes with .NET Framework, with no .NET SDK and
    no compile-time reference to Roslyn (Q369);
  - it calls `CSharpScript.RunAsync` and `ScriptState.ContinueWithAsync` by reflection, using the most derived
    `ReturnValue` (the pitfall of section 6);
  - it loads Roslyn from `<folder>\lib` by answering `AppDomain.AssemblyResolve` by simple name (section 6). It
    copies nothing of the old app.
- P3 Building it: Maven builds no C# on any system. The test fixture compiles the host with
  `%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe` into `target/`. Where the built host goes in the app and in
  the Windows package is decided in CS5/CS6, with the note for G1. CS4 adds no Maven plugin and no dependency.
- P4 The test installation: the fixture lays out a folder like an old installation (section 6, "minimal"):
  - an empty `STFU.AutoUploader.exe`;
  - in `lib`, the six DLLs from the NuGet packages of Microsoft.CodeAnalysis.Common, .CSharp, .Scripting.Common and
    .CSharp.Scripting 1.3.2, System.Collections.Immutable 1.3.1 and System.Reflection.Metadata 1.4.1, downloaded from
    nuget.org for the tests only (Q369);
  - a stand-in `STFU.Lib.Youtube.Automation.dll` with our own `StandardFunctions.GlobalFunctions`, compiled from test
    sources.
- P5 Pinned downloads: the fixture checks each package against a SHA-256 hash in the test code, so a changed package
  fails the test instead of running.
  - **Your OK to this list allows me to download these six .nupkg files from nuget.org once, here, to read their
    hashes** (about 8 MB in all; they stay in the scratchpad and are not committed).
  - The fixture caches them under `target/`, so a CI run downloads them once.
- P6 The shape of `GlobalFunctions` (its type, namespace and whether it is one text or several parts) is not
  written in analysis/17. With your OK I read only `StandardFunctions.cs` in legacy-csharp/ for it and add it to
  analysis/17 section 1.2. The stand-in copies the shape only, with our own texts (no code of the old app).
- P7 The protocol:
  - one message per line, UTF-8, words separated by one space, every text as Base64 of its UTF-8 bytes, so line
    breaks, quotes and umlauts pass unchanged;
  - session mode, `host session <folder>`: the JVM sends `CONSTANT <name> <text>` lines, `ASSEMBLY <text>` lines and
    `START`. The host answers `WARNING <text>` for each referenced assembly that could not be loaded, then `READY`,
    or `FAILED <text>` and ends;
  - after that, `RUN <code>` is answered by `VALUE <text>`, `COMPILE_ERROR <text>` or `RUNTIME_ERROR <text>`. The end
    of standard input ends the host;
  - check mode, `host check <folder>`: one line, `MET` or `MISSING <requirement> <text>`, then the host ends.
- P8 What a session does, in the old order (analysis/17 1.2):
  1. the referenced assemblies, each tried as a file path, then as a name, then in the GAC (one call that searches
     the GAC instead of the old fusion.dll code). An entry that fails gives a WARNING and the session goes on, as the
     old app only logged it;
  2. the standard functions: the parts of `GlobalFunctions`, run first;
  3. the seven constants as `const string <name> = @"<value>";`, with `"` doubled (the old app did not escape them;
     a deliberate fix, see section 6);
  4. then each `RUN` on the same state.
- P9 Results:
  - `VALUE` is the return value's `ToString()`, "" for a statement or null;
  - a `CompilationErrorException` gives `COMPILE_ERROR` with Roslyn's message, any other exception `RUNTIME_ERROR`
    with its type and message;
  - after either, the state stays as it was before that run (Q364 a: also after a failed preparation script);
  - `Console.Out` of the scripts goes to standard error, so a script's `Console.WriteLine` cannot break the protocol;
  - numbers are formatted in the user's culture, as in the old app (section 4; not tested, the runner's culture is
    fixed).
- P10 The check (analysis/17 P3, CS3 P6):
  - ROSLYN: the four Roslyn DLLs have the assembly version 1.3.1.0; the other two DLLs only have to load;
  - STANDARD_FUNCTIONS: the DLL has `StandardFunctions.GlobalFunctions`;
  - DOTNET: the host runs `1 + 1` and gets "2".
  When the host cannot start at all (no .NET Framework), the client gives DOTNET with the reason.
- P11 The Kotlin client (`LegacyCSharpHost`, adapter module): `check(hostExe, folder)` gives a `LegacyCSharpCheck`;
  `start(hostExe, folder, context)` gives a session whose `run(code)` gives a `ScriptOutcome`, and `close()` ends the
  process. Its encoding and decoding of the lines are unit tested on every system; the host itself only on Windows.
- P12 Working method: this machine has no .NET Framework, so each red and each green of a host test is one CI run.
  - A second workflow, `legacy-csharp-host.yml` (named `csharp-host.yml` in the end: `.gitignore`'s `legacy-*` hid the first name), runs only `mvn verify -pl stfu-testkit,stfu-adapter-legacy-csharp
    -am` on windows-latest, a few minutes per run instead of about eleven.
  - `ci.yml` gets the same step in its Windows job, so the host is tested on every run (Q369). It still runs on every
    push, and a newer push stops the older run.

## Tests
- [x] 1 Client, on every system: the lines of P7 are encoded and decoded both ways (Base64 of UTF-8; line breaks,
      quotes, umlauts, empty text); an unknown or broken answer line is an error naming the line's first word.
- [x] 2 Host start (Windows IT): `session` with the test installation answers READY after START; with a folder
      without `lib` it answers FAILED naming the missing DLL and ends.
- [x] 3 `RUN "1 + 1"` gives VALUE "2"; a statement (`var x = 5;`) gives VALUE ""; a null value gives "".
- [x] 4 One state per session: a variable and a function of an earlier run are seen by later runs (the preparation,
      a block and the cleanup of section 6).
- [x] 5 A compile error gives COMPILE_ERROR with Roslyn's text (CS0103); a thrown FormatException gives
      RUNTIME_ERROR naming it; after either, the earlier variables still work.
- [x] 6 The constants reach the script with their values; a name with `"` and a value with a line break and umlauts
      come through unchanged.
- [x] 7 The standard functions of the stand-in DLL run first: a script can call them without its own definition.
- [x] 8 Referenced assemblies: a path to a DLL, a name (`System.Xml`) and a GAC name load; a wrong entry gives one
      WARNING naming it, and the session is still READY.
- [x] 9 `Console.WriteLine("x")` in a script does not reach the protocol; the run still gives its VALUE.
- [x] 10 The end of standard input ends the host process; `close()` of the client ends it too.
- [x] 11 Check mode: the test installation is MET; a Roslyn DLL with another assembly version (a stand-in built with
      version 1.0.0.0) gives ROSLYN naming it; a stand-in DLL without `GlobalFunctions` gives STANDARD_FUNCTIONS; a
      host that cannot be started gives DOTNET.
- [x] 12 Fixture: a downloaded package with a wrong hash fails before anything runs.
- [x] 13 Done:
  - full build green, CI green on every job (with the host step on Windows);
  - README (the host, the protocol, how its tests run), analysis/17 (the shape of GlobalFunctions, P6);
  - PLAN CS4 ticked.
