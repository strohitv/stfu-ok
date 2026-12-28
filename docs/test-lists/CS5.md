# CS5 The C# adapter: test list (DEC X12, Q84, Q361, Q364, Q369; analysis/17 P2, P3, P5; CS3 P7, CS4 P1)

Q372 is answered (a) (DEC "Answer during CS5"): the app compiles the host on the user's machine.

## Proposals
- P1 Scope:
  - `FolderLegacyCSharpRuntime` gets the host: requirement 6 through the host's check, which replaces "no host in
    this build" (CS3 P7);
  - `open` starts one host per video (Q361 b), with timeouts;
  - the ScriptPort contract runs for the C# sessions too; the Kotlin one already runs;
  - the app gets its host (Q372);
  - the wiring.
  No UI and no texts (CS6). The core does not change.
- P2 The host for the app (Q372 a):
  - the source `LegacyCSharpHost.cs` moves to the module's resources, so the JAR carries it; the test fixture compiles
    the same file;
  - `HostBuild` compiles it with `%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe` into
    `<app data>/legacy-csharp/stfu-ok-legacy-csharp-host.exe`, beside a file with the source's SHA-256. It compiles
    again only when that hash differs, one build at a time, first to a temporary name and then moved into place;
  - a missing csc.exe or a failed compile gives requirement 6 (DOTNET) with the reason (csc's messages are logged).
  It only runs once points 1-5 are met, so never on macOS or Linux.
- P3 The check: points 1-5 as in CS3, then the host's check (CS4 P10). That gives MET, or ROSLYN (wrong version),
  STANDARD_FUNCTIONS or DOTNET. A host that does not answer within 30 s is ended and gives DOTNET. The 30 s cover
  the cold start of Roslyn (2-4 s in CS2), not a user script.
- P4 `open(folder, context)` starts the host in session mode with the constants and the referenced assemblies:
  - each assembly that does not load gives one log warning naming the entry (Q364: reported as for Kotlin; never
    code or results, Q39c);
  - a start that fails (FAILED, the host ends, or no READY within 30 s) throws nothing. It gives a session whose every
    run is a runtime error naming the reason, so the evaluator reports it per block, as for Kotlin (DEC QL14).
- P5 Runs, by the Kotlin rules of Q84:
  - each run waits at most `stfu.scripts.timeout` (default 10 s, at least 1 s, the same property);
  - on a timeout the host process is ended, since a running C# script cannot be stopped safely (analysis/17 P2). That
    run is `TimedOut`; every later run of the video gives the runtime error "an earlier script of this video timed
    out", as in Kotlin;
  - a host that ends by itself gives the runtime error "the C# host ended", for that run and every later one;
  - after `close` a run gives "the script session is closed", and `close` twice does nothing.
- P6 Lifetime: a video's host lives until its session closes (its cleanup, or the entry leaves the queue;
  `ScriptSessions`). When stfu-ok ends, the host's standard input ends and the host ends with it (CS4 test 10). Each
  waiting host costs about 60-75 MB (CS2); with many queued C# videos that adds up, which Q361 (b) accepted.
- P7 Testability: an internal interface between `FolderLegacyCSharpRuntime` and the host (check and start), so the
  runtime's rules (P3, P4) are unit tested on every system with a fake host. The real host and the timeouts are tested
  on Windows (ITs with `while (true) { }` and a timeout of 1 s; the 30 s of P3 and P4 can be set in the tests).
- P8 Wiring (`LegacyCSharpConfiguration`): `FolderLegacyCSharpRuntime` with the `HostBuild` in the app data folder
  (the folder of stfu.db, as for the extra JARs, DEC Q87) and `stfu.scripts.timeout`. The host's standard error
  (where scripts' `Console` output goes) is discarded; the old app showed it nowhere either.

## Tests
- [x] 1 `HostBuild` (every system, with a fake compiler):
      - the first call compiles and writes the hash;
      - a second call reuses the exe;
      - a changed source compiles again;
      - a failed compile is an error with the compiler's messages and leaves no exe behind;
      - two calls at once compile once.
      On Windows (IT): the real csc.exe builds an exe that answers the check.
- [x] 2 Runtime, point 6 (fake host): after points 1-5 the host's answer is the check's answer (MET, ROSLYN,
      STANDARD_FUNCTIONS, DOTNET); a build that fails gives DOTNET with its reason; the old "no host in this build"
      test is replaced (CS3 P7).
- [x] 3 Runtime, open (fake host): the session is the host's; each warning gives one log entry naming the entry,
      without code; a failed start gives a session whose runs are runtime errors naming the reason, and nothing is
      thrown.
- [x] 4 Windows IT, check: the test installation is MET through `FolderLegacyCSharpRuntime` with a real
      `HostBuild`; a missing csc.exe gives DOTNET naming its path.
- [x] 5 Windows IT, timeout: `while (true) { }` with a 1 s timeout gives TimedOut, the host process is gone, and the
      next run gives "an earlier script of this video timed out".
- [x] 6 Windows IT: a script that ends the host (`System.Environment.Exit(3)`) gives "the C# host ended", and so does
      the next run.
- [x] 7 Windows IT: a host that gives no READY within the start timeout (a stand-in whose `GlobalFunctions` part
      loops) gives a session whose runs name the start timeout; the host is gone.
- [x] 8 ScriptPort contract for the C# sessions (`LegacyCSharpScriptPortContractIT`, Windows): value "42", compile
      error, runtime error, going on after errors, closing twice. The Kotlin contract stays green.
- [x] 9 Wiring: the app context starts with the runtime (StfuOkApplicationIT); the architecture tests pass.
- [x] 10 Done:
  - full build green, CI green on every job;
  - README (where the host comes from, timeouts, lifetime), DECISIONS (Q372);
  - PLAN CS5 ticked.
