# CS3 Core and settings: test list (DEC X12, "The legacy C# mode", "Answers to the CS1 questions"; analysis/17 P3-P5)

## Proposals
- P1 Scope: the template's "Legacy C# Support" flag, the folder of the user's old stfu installation, the requirements
  check (analysis/17 P3) and what the core does with a flagged template (P4, P5). No host (CS4), no C# ScriptPort
  (CS5), no UI controls (CS6). The UI only keeps the flag when it saves.
- P2 Few connections, so the feature is easy to remove (Q358): the core's parts sit in their own files (domain
  `LegacyCSharp*`, an outbound port, an inbound port) and touch `TemplateEvaluator` in one place. The adapter is a new
  module `stfu-adapter-legacy-csharp`; CS5 adds its ScriptPort there.
- P3 The flag: `Template.legacyCSharp` (default false), stored in the new column `template.legacy_csharp` (migration
  V16 for SQLite and PostgreSQL, false for every existing template). It decides which code runs, so it is changed
  only through `updateScripts` (EDIT_SCRIPTS, like the scripts and the JAR list, DEC Q167). `update` keeps the stored
  value. `duplicate` copies it, and the export writes it as `legacyCSharp`.
- P4 The folder: one installation-wide value, not account-scoped, like the other template settings (DEC P3). It is
  stored in `app_setting` under the key `legacyCSharp.folder`, blank meaning not set. It names the DLLs that stfu-ok
  will load, so it gets its own inbound port, `LegacyCSharpSupportPort`, with `folder` (READ) and `saveFolder`
  (EDIT_SCRIPTS, like the JAR list). It is not part of `saveSettings`. The value is stored as given; a folder that
  does not meet the requirements can still be saved.
- P5 The requirements check: `LegacyCSharpSupportPort.requirements` (READ) checks the saved folder each time it is
  asked, with no cache, so a later fix counts at once. The answer is "met", or the first point that is not met with
  a detail: the missing file names, or the folder. The points, in this order:
  1. WINDOWS (Q362);
  2. FOLDER: set and an existing folder;
  3. PROGRAM: `STFU.AutoUploader.exe` in it;
  4. ROSLYN: in `lib`, `Microsoft.CodeAnalysis.dll`, `Microsoft.CodeAnalysis.CSharp.dll`,
     `Microsoft.CodeAnalysis.Scripting.dll`, `Microsoft.CodeAnalysis.CSharp.Scripting.dll`,
     `System.Collections.Immutable.dll` and `System.Reflection.Metadata.dll`, every missing one named;
  5. STANDARD_FUNCTIONS: `lib\STFU.Lib.Youtube.Automation.dll` (Q357);
  6. DOTNET: the host starts, answers and runs `1 + 1` (P3 points 3 and 4).
  CS6 turns the point into the red message.
- P6 The adapter checks points 1-5 on the real file system. It checks only that the files exist. The assembly
  versions (1.3.1.0 in analysis/17 P3) are checked by the host, which can read them (CS4/CS5). This is a deliberate
  narrowing of P3 for CS3.
- P7 Point 6 needs the host, which does not exist before CS4/CS5. Until then a folder that passes points 1-5 gets
  DOTNET with the detail "no host in this build". CS5 replaces that.
- P8 Evaluating a flagged template (`TemplateEvaluator`):
  - The requirements are checked each time a flagged template is evaluated (P3 "again when evaluated").
  - Met: the session comes from the C# port, opened with the folder and a `ScriptContext` that has the seven
    constants and only the template's own list as the referenced assemblies (P4: the global extra-JAR list does not
    apply).
  - The preparation script, every `<<< >>>` and the cleanup script run on that session. Problems are reported as for
    Kotlin (Q364, DEC QL14).
  - A template without the flag runs as before, through the Kotlin port.
- P9 Requirements not met (P5):
  - The template stays usable. Its preparation and cleanup scripts are not run, every `<<< >>>` gives "", and
    `<field>` and every other value are filled as usual.
  - There is one log warning per evaluated video, naming the template and the missing point. It never contains code
    or results (DEC Q39c). The queue entry is not marked (QL14).
  - A check that throws counts as not met, with its message, and never stops a scan (QL14).
  - The C# port is not opened.
- P10 The text of the template's JAR field ("Referenzierte JARs" vs. "Assemblies") and every other text come in CS6.
  CS3 adds no resource bundle entries.

## Tests
- [x] 1 Core, template data: a new template has `legacyCSharp` false; `updateScripts` sets and clears it (EDIT_SCRIPTS,
      denied without it, TEMPLATE_NOT_FOUND in the recycle bin as for the scripts); `update` with another value keeps
      the stored one; `duplicate` copies it (TemplateServiceTest).
- [x] 2 Persistence: the flag is stored and read back, also after an update (TemplateRepositoryContract, SQLite and
      PostgreSQL); migration V16 gives existing templates false (SqliteMigrationTest, PostgresMigrationIT).
- [x] 3 Export: a template's `legacyCSharp` is written (JacksonExportWriter test).
- [x] 4 UI keeps the flag: saving a template with changed scripts sends its stored `legacyCSharp` along, and adding a
      template sends false (TemplateEditModel test with FakeTemplatePorts).
- [x] 5 Folder setting: blank until saved; saved and read back (contract for the new Jdbc repository, SQLite and
      PostgreSQL, key `legacyCSharp.folder`); `saveFolder` needs EDIT_SCRIPTS, `folder` READ (service test).
- [x] 6 `requirements` gives the adapter's answer for the saved folder, asked again on each call (a later change of the
      fake's answer is seen); needs READ.
- [x] 7 Adapter, in order (@TempDir, os name injected):
      - not Windows gives WINDOWS;
      - a blank folder or one that does not exist gives FOLDER;
      - without `STFU.AutoUploader.exe` it gives PROGRAM;
      - with Roslyn DLLs missing it gives ROSLYN naming each missing one (file names case-insensitive, as on Windows);
      - without `STFU.Lib.Youtube.Automation.dll` it gives STANDARD_FUNCTIONS;
      - with every file present it gives DOTNET "no host in this build" (P7).
- [x] 8 Evaluator, met: a flagged template's preparation script, blocks and cleanup script go to the C# port's session
      (fake), not to the Kotlin port; the context has the seven constants and the template's list only, without the
      global list; a compile error in a block gives "" and one warning as for Kotlin.
- [x] 9 Evaluator, not met: no port is opened; the details have every `<<< >>>` as "", the `<field>` values and the
      other values; the preparation and cleanup scripts are not run; exactly one warning names the template and the
      point and holds no code; a throwing check gives the same with its message.
- [x] 10 Evaluator: a template without the flag still uses the Kotlin port with the global and the template's JARs
      (existing tests stay green, one new test with the C# fake present but unused).
- [x] 11 Architecture: the new module follows the adapter rules; the core has no file system access for the check
      (ArchitectureTest).
- [x] 12 Done: full build green, CI green on every job, README (Legacy C# Support: what CS3 brings), PLAN CS3 ticked
      (also the unticked analysis/17 line of CS1, which is done).
