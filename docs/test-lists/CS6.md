# CS6 UI: test list (DEC X12, "The legacy C# mode", "Answers to the CS1 questions" Q362, Q365-Q367; Q372; analysis/16, 17)

## Proposals
- P1 Scope:
  - the checkbox "Legacy C# Support" in the template's expert mode, with its note and the red message;
  - the folder in the settings group "Legacy C# Support";
  - the C# standard functions on a tab of their own;
  - the texts in German and English;
  - the colour of the message in every palette;
  - the note for G1.
  The core and the adapters do not change.
- P2 Templates window (Q365 changed, Q362):
  - on Windows, the scripting tab gets the checkbox "Legacy C# Support" as its last item, under the inner tabs,
    always shown in expert mode, whether a folder is set or not;
  - under the checkbox, always, the line of Q366: "Nur für den Übergang: führt die Skripte dieses Templates mit der
    C#-Engine deiner alten STFU-Installation aus. Wird nicht weiterentwickelt. Schreibe die Skripte nach Kotlin um."
    / "For the transition only: runs this template's scripts with the C# engine of your old STFU installation. Not
    developed further. Rewrite the scripts in Kotlin.";
  - on macOS and Linux there is no checkbox and no line. A template that has the flag (from a shared database, for
    example) shows only the red message (WINDOWS) in that place.
- P3 Saving: the box counts as a change of the scripts (dirty, "Verwerfen" restores it). "Speichern" sends it with
  `updateScripts` (EDIT_SCRIPTS), as the scripts are sent (DEC Q167, CS3 P3).
- P4 The check:
  - the window asks `LegacyCSharpSupportPort.requirements` the first time a template with the box ticked is shown, or
    the box is ticked, and keeps the answer until the window closes. The answer depends on the installation, not on
    the template;
  - the check may build the host and start Roslyn (seconds, CS5 P3), so it runs off the JavaFX thread. Meanwhile the
    place shows "Voraussetzungen werden geprüft …" / "Checking the requirements …";
  - with the requirements met there is no message.
- P5 The red message, one per requirement, each naming what is missing and what to do, ending with "Bis dahin bleiben
  alle <<< >>>-Blöcke dieses Templates leer." / "Until then every <<< >>> block of this template stays empty." ({0}
  is the detail of the check):
  - WINDOWS: "Legacy C# Support gibt es nur unter Windows." / "Legacy C# Support is available on Windows only."
  - FOLDER: "Legacy C# Support ist nicht verfügbar: Der Ordner der alten STFU-Installation ist nicht gesetzt oder
    existiert nicht ({0}). Wähle ihn in den Einstellungen unter „Legacy C# Support“." / "Legacy C# Support is not
    available: the folder of the old STFU installation is not set or does not exist ({0}). Choose it in the settings
    under "Legacy C# Support"."
  - PROGRAM: "… In diesem Ordner fehlt STFU.AutoUploader.exe. Wähle den Ordner, in dem die alte STFU-Installation
    liegt." / "… STFU.AutoUploader.exe is missing in this folder. Choose the folder of the old STFU installation."
  - ROSLYN: "… Im Ordner lib der alten STFU-Installation fehlen Roslyn-Dateien oder sie haben eine andere Version
    ({0}). Stelle die alte STFU-Installation wieder her." / "… Roslyn files are missing in the lib folder of the old
    STFU installation, or have another version ({0}). Restore the old STFU installation."
  - STANDARD_FUNCTIONS: "… STFU.Lib.Youtube.Automation.dll im Ordner lib fehlt oder hat keine Standardfunktionen
    ({0}). Stelle die alte STFU-Installation wieder her." / "… STFU.Lib.Youtube.Automation.dll in the lib folder is
    missing or has no standard functions ({0}). Restore the old STFU installation."
  - DOTNET: "… .NET Framework 4.8 fehlt oder der C#-Host startet nicht ({0}). Installiere .NET Framework 4.8 von
    Microsoft." / "… .NET Framework 4.8 is missing or the C# host does not start ({0}). Install .NET Framework 4.8
    from Microsoft."
  ("…" stands for the first sentence of FOLDER.)
- P6 Accessibility of the message (analysis/16, WCAG 1.4.1, 1.4.3, 4.1.2; Q366):
  - the message is red text with a "⚠" in front, so it is never shown by colour alone;
  - its colour is a new palette colour `-stfu-warning-text` in all four palettes (light, dark, both high contrast),
    at least 4.5:1 against the window background;
  - the checkbox's accessible help is the line and the message, so a screen reader reads them with the checkbox;
  - the message label wraps, so nothing is cut off at 200 %.
- P7 The C# standard functions (Q367 b): on Windows, while the box is ticked, the scripting tab gets the inner tab
  "C#-Standardfunktionen (read-only)" / "C# standard functions (read-only)" after "Systemfunktionen (read-only)". It
  holds a read-only text of our own, from analysis/17 1.2 and no code of the old app:
  - the automatic usings (System, System.Collections.Generic, System.IO, System.Text, System.Threading);
  - one line each for `ReadFile(path)`, `FindNumber(input, numberToFind = 1)` (the decimal separator of the
    system's language counts as part of a number) and `RemoveLeadingZeros(input)`;
  - a note that they come from the user's old installation.
- P8 Referenced assemblies (analysis/17 P4, CS3 P10): while the box is ticked, the inner tab "Referenzierte JARs"
  is called "Referenzierte Assemblies" / "Referenced assemblies". Its button reads "Assembly hinzufügen..." / "Add
  assembly..." and chooses a `.dll`; the same field holds the list.
- P9 Settings (Q365 changed, Q362):
  - on Windows, the last group of the settings dialog is "Legacy C# Support": a field "Ordner der alten
    STFU-Installation (Legacy C# Support)" / "Folder of the old STFU installation (Legacy C# Support)" with a button
    "Durchsuchen..." / "Browse..." (a folder chooser);
  - under the field, the answer of the check for the saved folder, read when the dialog opens: the message of P5, or
    "Die Voraussetzungen sind erfüllt." / "The requirements are met.";
  - "Speichern" saves the folder with `saveFolder` (EDIT_SCRIPTS), after the other settings and as given;
  - on macOS and Linux the group is not there, and nothing is saved for it.
- P10 G1 (the package): with Q372 (a) nothing goes into the Windows package. The JAR carries the host's source, and
  the app builds the host in its data folder. CS6 adds this as a note to G1 in PLAN.md: an antivirus may look at the
  new exe; the package needs no .NET.

## Tests
- [x] 1 Templates model, Windows: a template with the box ticked asks for the requirements once, shows the checking
      text, then the message for each of the six requirements as in P5 with its detail, and nothing when they are
      met; a second ticked template asks no more.
- [x] 2 Templates model: ticking the box makes the template dirty; "Speichern" sends `legacyCSharp` true with
      `updateScripts`, unticking sends false; "Verwerfen" restores the stored value; an unticked template asks for
      nothing.
- [x] 3 Templates model, macOS and Linux: no checkbox and no line; a template with the flag shows the WINDOWS message;
      one without the flag shows nothing.
- [x] 4 Templates model: the C# functions tab is there only on Windows while the box is ticked; the JAR tab's title
      and button switch to "Assemblies" with the box, and the chooser filters `.dll`.
- [x] 5 Settings model, Windows: the folder is read when the dialog opens, with the check's answer under it;
      "Speichern" calls `saveFolder` with the field's text after `saveSettings`; a refused `saveFolder` shows the
      error and keeps the dialog open.
- [x] 6 Settings model, macOS and Linux: no group, and `saveFolder` is never called.
- [x] 7 Views: the FXML loads; the checkbox and its texts are the last item of the scripting tab, and the group is the
      last of the settings dialog. The accessibility audit (labels, names, help) passes for both windows.
- [x] 8 Accessibility: the checkbox's accessible help holds the line and the message; the message starts with "⚠";
      the message label wraps.
- [x] 9 Palettes: `-stfu-warning-text` exists in all four palettes and has at least 4.5:1 against the background
      (PalettesTest).
- [x] 10 Texts: every new key is in German and English (the bundle test); "veraltet" is in none of them (DEC
      naming).
- [ ] 11 Done:
  - full build green, CI green on every job;
  - README (the controls), PLAN (the note for G1, CS6 ticked).
