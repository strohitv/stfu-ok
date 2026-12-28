# C# script compatibility (step CS1, DEC X12)

Owner request 2026-12-28: a template can run its scripts as C# through Roslyn, as the old app did. The user gives
the location of their own installation of the original C# stfu; if its requirements are met, the template's
scripts run as C# instead of Kotlin. This document reads the old app's scripting in legacy-csharp/ (paths below are
relative to it), maps it onto stfu-ok, and lists what the owner decides (docs/QUESTIONS.md, "Open questions from
CS1"). Nothing is built in CS1.

The owner's plan of 2026-12-28 (DEC "The legacy C# mode") frames it: a courtesy for power users, called outdated
(legacy) everywhere, nothing shipped (no Roslyn, no .NET), a hidden checkbox per template, a red message when a
requirement is missing, and the template stays usable with every `<<< >>>` as "". The proposals below follow it.
The answers of the same day (DEC "Answers to the CS1 questions") name it "Legacy C# Support", choose one host process
per video (Q361) and ask for as few connections to the rest of the app as possible, so that it can be removed later
(Q358). Q356, Q357 and Q362 are answered (a): Roslyn and the standard functions from the user's installation, Windows only.

## 1 How the old app runs C# (read in the code, 2026-12-28)

### 1.1 Engine and installation
- Roslyn scripting 1.3.2 (packages Microsoft.CodeAnalysis.Common, .CSharp, .Scripting.Common, .CSharp.Scripting
  1.3.2; assembly version 1.3.1.0), with System.Collections.Immutable 1.3.1 and System.Reflection.Metadata 1.4.1
  (STFU.Lib.Youtube.Automation/STFU.Lib.Youtube.Automation.csproj:39-48, packages.config). Roslyn 1.3 compiles C# 6.
- .NET Framework 4.6.1, Windows Forms (STFU.Executable.AutoUploader/*.csproj `TargetFrameworkVersion`); the readme
  asks for ".NET Framework 4.6.1 or higher" (readme.md:4).
- Layout of an installation: the program STFU.AutoUploader.exe in the folder itself, the libraries in its
  subfolder `lib` (OutputPath `..\bin\` and `..\bin\lib\`), found through `<probing privatePath="lib"/>` and 14
  binding redirects (only two of them, System.Collections.Immutable and System.Reflection.Metadata, matter for Roslyn;
  corrected in CS2) (STFU.Executable.AutoUploader/App.config:5-40). The app's version is 0.7.0
  (STFU.Executable.AutoUploader/Properties/AssemblyInfo.cs).
- Distribution: a download folder (readme.md:3) and the old Updater; no installer, so "the location" is a folder the
  user chooses.

### 1.2 One evaluator per video (Programming/ExpressionEvaluator.cs)
- Created for each video when it is found or added (Internal/Templates/TemplateVideoCreator.cs:68), with the video
  path, the template's name, its planned videos, the preparation script, the cleanup script and the referenced
  assemblies text.
- Order on creation (ExpressionEvaluator.cs:57-150):
  1. Referenced assemblies: one per line, lines starting with `//` and empty lines skipped; each tried as a file
     path (`Assembly.LoadFrom`), then as a name (`Assembly.Load`), then in the GAC (AssemblyNameResolver.cs, the
     fusion.dll assembly cache); a line that fails all three is only logged.
  2. The standard functions (Programming/StandardFunctions.cs): one usings block (System, System.Collections.Generic,
     System.IO, System.Text, System.Threading) and three functions, `ReadFile(path)`, `FindNumber(input,
     numberToFind = 1)` (the decimal separator of the current culture counts as part of a number), and
     `RemoveLeadingZeros(input)`. They run as the first parts of the script state, without the referenced assemblies.
     Shape (read in CS4, Programming/StandardFunctions.cs:1-7): namespace `STFU.Lib.Youtube.Automation.Programming`,
     `public static class StandardFunctions` with the expression-bodied `public static string[] GlobalFunctions`, four
     parts (the usings block, then one part per function), each run in order.
  3. The constants `file`, `filename`, `fileext`, `filenameext`, `folder`, `foldername`, `template`, each as
     `const string <name> = @"<value>";` (ExpressionEvaluator.cs:19-29, 124-129). A value is not escaped: a `"` in
     the template's name breaks that line.
  4. The preparation script, with the referenced assemblies (`ContinueWithAsync(script, Options)`).
- Fields: title, description, thumbnail path, tags, in this order (TemplateVideoCreator.cs:71-104). In each field,
  `<<< code >>>` runs on the same script state (so it sees the variables of the preparation script and of earlier
  blocks) and is replaced by its value's `ToString()` ("" for no value); `<name>` takes the planned video's field.
  After that every `<` and `>` is removed.
- Cleanup: the cleanup script runs on the same state when the upload has completed
  (`job.UploadCompletedAction`, AutomationUploader.cs:369 and Forms/MainForm.cs:1190), before the video is moved.
  The state lives in memory only; it is gone when the app ends before the upload completes.

### 1.3 Errors in the old app
- A compile error is caught and only logged: in a block it gives "" (ExpressionEvaluator.cs:320-345); in the
  preparation script it replaces the whole state by a new one with only `using System;`
  (ExpressionEvaluator.cs:142-146), so the later blocks of that video lose the standard functions, the constants and
  the referenced assemblies.
- Only `CompilationErrorException` is caught. Any other exception of a script is not caught there; where it ends
  was not followed further.
- No timeout: a script that does not end blocks the video's creation.

### 1.4 The template editor (Forms/TemplateForm.cs)
- `IsValid` checks that every `<` and `<<<` is closed (TemplateForm.cs:616-619); `GetFieldNames` lists the planned
  videos' fields (TemplateForm.cs:1035).

## 2 Where stfu-ok stands
- The core is already language-neutral: `ScriptPort.open(ScriptContext)` gives one `ScriptSession` per video,
  `run(code)` returns `Value`, `CompileError`, `RuntimeError` or `TimedOut` (stfu-core .../port/outbound/ScriptPort.kt).
  `TemplateEvaluator` does the old order (preparation, title, description, thumbnail, tags; cleanup later on the same
  session), parses `<field>` and `<<< >>>` itself, and reports every problem (DEC QL14) instead of hiding it.
- `ScriptContext` carries the seven constants of 1.2 (ScriptConstants.kt) and a list of extra JARs (DEC QL2), from
  the template's `extraJars` text and a global list, with the same "one per line, `//` skipped" rule.
- The Kotlin adapter (stfu-adapter-script, DEC Q83) and stfu-script-api give the three standard functions in
  Kotlin, with both spellings (`ReadFile` and `readFile`); a 10 s timeout per run (DEC Q84).
- Old templates: DEC Q15 says imported templates keep their script text unchanged, are marked "needs conversion" and
  stay out of the AutoUploader until saved. The import itself is not built; D3 wrote only proposals
  (docs/analysis/10-import-and-move-proposals.md). Today a C# script reaches stfu-ok only when a user pastes it.

So C# needs no change to the core's evaluation: a second `ScriptPort` adapter runs C#, and the template says which
adapter it uses.

## 3 Proposal

### P1 What is taken from the user's installation
Only what runs the scripts (Q356): the Roslyn and support DLLs of its `lib` folder. stfu-ok ships no Roslyn and copies
no code of the old app. Two ways for the standard functions (Q357): read them at run time from the user's
STFU.Lib.Youtube.Automation.dll (its public `StandardFunctions.GlobalFunctions`), which gives exactly the old
behavior; or stfu-ok's own C# port of the three functions, tested against the Kotlin ones.

### P2 How stfu-ok calls it: a small .NET host process
- Never in the JVM. A small program of stfu-ok's own (source in this repository, for .NET Framework 4.8, which
  Windows 10 and 11 bring), started by the new adapter as a separate process: it loads the Roslyn DLLs from
  `<location>\lib` by name (its own resolver in place of the old app's probing path and binding redirects), and
  talks to the JVM over standard input and output, one message per line: open a session with the constants and the
  referenced assemblies, run code, close.
- One host process per video (Q361 b): it lives as long as the video's session (the old app keeps every video's
  state until its upload completes; stfu-ok keeps the session the same way).
- Timeout (DEC Q84): the host cannot stop a running script safely, so the adapter ends that video's host process
  after the timeout; that run is `TimedOut`, and the video's later runs (the cleanup script) give a runtime error.
- Errors as in stfu-ok, not as in the old app (a deliberate difference, Q364): a compile error is `CompileError`
  with Roslyn's message, any other exception `RuntimeError`; a failed preparation script keeps the session as it was
  (the old app threw the constants and functions away, 1.3).
- Building it needs a .NET build in CI (a new build dependency: the .NET SDK, and for the host's tests the Roslyn
  1.3.2 NuGet packages laid out like an old installation). Q358 offers a variant without a build: a PowerShell
  script that ships with stfu-ok and is run by Windows PowerShell 5.1 (part of Windows, on .NET Framework).

### P3 "The requirements are met"
Checked when the location is set and again when a C# template is evaluated:
1. Windows (Q362 asks whether macOS and Linux with Mono should be considered at all).
2. The folder holds STFU.AutoUploader.exe and `lib` with the four Roslyn DLLs of assembly version 1.3.1.0,
   System.Collections.Immutable and System.Reflection.Metadata, and STFU.Lib.Youtube.Automation.dll for the
   standard functions (Q357 a).
3. .NET Framework 4.6.1 or later is installed (the host starts and answers).
4. The host can open a session and run `1 + 1`.
The checkbox shows the result: nothing extra when it is met, otherwise the red message (Q366). Where both are
shown is Q365.

### P4 Which parts run as C#
In a template with the legacy box ticked (Q360): the preparation script, every `<<< >>>` block and the cleanup script. `<field>` placeholders
stay with the core, as now. The template's "Referenzierte JARs" list becomes "Referenzierte Assemblies" (paths or
names, as in the old app, 1.2 step 1); the global extra-JAR list does not apply to C#.

### P5 When the requirements are not met
As the owner decided: the template stays usable; the C# preparation and cleanup scripts are skipped, every `<<< >>>`
gives "", `<field>` is filled as usual. A red message right at the checkbox names the missing point and what to do
(Q366); the video and the log say it too (Q364). No fallback to Kotlin (C# code does not compile as Kotlin).

### P6 Security
The same rules as for Kotlin scripts (spec/06 rule 10, DEC Q7): the host gets the constants and the assembly list,
never an account or a credential. It runs only the user's own installation, chosen by the user; stfu-ok downloads
nothing. A C# script can do what the user can do, as a Kotlin script can.

### P7 The fixed decision
CLAUDE.md says "Scripts: Kotlin scripting host API with a custom script definition. No JSR-223." CS needs an
addition, for example: "On Windows, a template may use C# instead (DEC X12): a separate .NET host process with the
Roslyn DLLs of the user's own C# stfu installation; the core sees only the ScriptPort." Only the owner changes
CLAUDE.md (Q363).

## 4 Risks to try first
- Loading Roslyn 1.3.2 from another folder without the old app's App.config (binding redirects): tried in CS2, it
  works (section 6).
- Roslyn 1.3 knows C# 6 only; scripts the old app ran are C# 6, so this is no change for them.
- The host's culture decides number formats in `ToString()` and `FindNumber`, as in the old app; it runs with the
  user's culture.

## 5 Steps after CS1 (proposed, refined after the answers)
- CS2 Spike (throw-away, never committed): the host loads Roslyn 1.3.2 from a folder laid out like an old
  installation, on the Windows CI runner. Gate: stop.
- CS3 Core and settings: the template's script language, the setting for the location, the requirements check (P3,
  P5). Gate: test list.
- CS4 The .NET host and its tests in CI (P2). Gate: test list.
- CS5 The adapter: a second ScriptPort, the ScriptPort contract tests for both adapters. Gate: test list.
- CS6 The UI: the language choice in the template, the location in the settings, the C# standard functions in
  "Systemfunktionen (read-only)"; the host in the Windows package (a note for G1). Gate: test list.
- CS7 Check by hand with the owner's own old installation on Windows, README and accessibility of the new controls.
  Gate: stop.

## 6 Findings of the CS2 spike (2026-12-28)
Throw-away spike on the branch spike/CS2-roslyn (DEC Q368, never merged), CI run 52310079745 on windows-latest
(.NET Framework release key 533509, 4.8.1; CLR 4.0.30319.42000, 64-bit). Two folders laid out like an old
installation (`STFU.AutoUploader.exe` and `lib`), filled from the NuGet packages of the old packages.config: "minimal"
with the four Roslyn 1.3.2 packages, System.Collections.Immutable 1.3.1 and System.Reflection.Metadata 1.4.1 (6 DLLs),
"full" with all System.* packages of the old app too. A stand-in STFU.Lib.Youtube.Automation.dll with our own
`StandardFunctions.GlobalFunctions` texts. The host ran from another folder, three times (minimal; full; full with
de-DE). All three runs gave the same results:
- Loading works without App.config: the host loads `lib\Microsoft.CodeAnalysis.CSharp.Scripting.dll` and answers
  `AppDomain.AssemblyResolve` by simple name from `lib`. That handler replaces the probing path and the binding
  redirects: Roslyn asked for System.Collections.Immutable 1.1.37.0 and 1.2.0.0 (got 1.2.1.0) and
  System.Reflection.Metadata 1.2.0.0 (got 1.4.1.0). It also asked for System.Runtime.Loader, which is in no layout and
  is not needed. Only the six DLLs of "minimal" are used; the System.* packages of "full" change nothing.
- The host was compiled with the C# 5 compiler that comes with .NET Framework (`csc.exe`), with no .NET SDK and no
  compile-time reference to Roslyn: it calls `CSharpScript.RunAsync` and `ScriptState.ContinueWithAsync` by
  reflection. Pitfall: `ScriptState<T>.ReturnValue` hides `ScriptState.ReturnValue`, so `GetProperty("ReturnValue")`
  throws AmbiguousMatchException (the first run failed on that); the property of the most derived type is needed.
- Standard functions: reading `GlobalFunctions` by reflection from the DLL in `lib` and running its parts first works
  (Q357 a). The real DLL (with its own references to Roslyn, log4net and others) is not tried; that is CS7.
- One state per video works as in the old app: variables and functions of the preparation script are seen by later
  blocks and by the cleanup script.
- Errors: a compile error is `Microsoft.CodeAnalysis.Scripting.CompilationErrorException` with Roslyn's message
  ("(1,1): error CS0103: The name 'undefinedName' does not exist in the current context"); an exception of the script
  comes as itself (System.FormatException). After either, the previous state still works (Q364 a needs no extra work).
- Constants: `const string template = @"Let's Play ""Zelda""";` works, so a `"` is escaped by doubling it.
- Language: C# 6 (string interpolation) works, C# 7 (tuples) gives a compile error, as expected.
- `#r "System.Xml"` (an assembly by name) works.
- Culture: `(1.5).ToString()` gives "1.5" in en-US and "1,5" in de-DE; the host's thread culture decides.
- Time and memory (one run, not a benchmark): first script after 2.2-3.8 s (cold start), all 13 steps after
  2.6-4.5 s; working set 56 MB after the first script, 73 MB after all. Each run adds a dynamic assembly that stays
  in the process; with one host per video (Q361 b) it ends with the process.
- Not tried: the stdin/stdout protocol, ending the process on a timeout, a real old installation, 32-bit.
- For CS4: Q369 asks whether the host is built with the .NET Framework's own compiler, as in the spike.
