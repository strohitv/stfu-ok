# BUG4 The Legacy C# Support check is not run again after a new folder: test list (owner 2026-12-29, CS7 F2)

Seen by the owner (CS7 A1): after a new folder is chosen in the settings group "Legacy C# Support", the answer of the
check stays the old one; only reopening the settings shows the new one. The owner: reopening is a no-go; an automatic
check after a changed folder is preferred, a "check again" button only if that is not possible.

Cause (read in the code): `LegacyCSharpGroup.read()` checks once, when the dialog opens, and the port can only check
the saved folder (`LegacyCSharpSupportPort.requirements(caller)` reads it from the settings). The folder in the dialog
is saved only with "Speichern".

## Proposals
- P1 An automatic check, no button: the folder in the field is checked again whenever it changes. Chosen with
  "Durchsuchen..." it is checked at once; typed, it is checked when the field loses the focus or on Enter, not on
  every character (one check may take up to 30 s the first time, CS7 A1).
- P2 A new port method `LegacyCSharpSupportPort.check(caller, folder)`: checks the given folder now, without saving
  it. Permission EDIT_SCRIPTS: the check loads and runs the Roslyn DLLs of that folder (`1 + 1`, analysis/17 P3), and
  naming the DLLs that will run already needs EDIT_SCRIPTS when saving (CS3 P4). `requirements(caller)` (the saved
  folder, READ) stays for the templates window and the first check when the dialog opens.
- P3 While a check runs the group shows "Voraussetzungen werden geprüft …" as today; the check runs on the core
  executor, the dialog stays usable, and "Speichern" does not wait for it (it saves the folder in the field, as
  today). Only the answer for the folder that is in the field now is shown: an answer that arrives after the folder
  changed again is dropped.
- P4 A folder that is the same as the one checked last is not checked again (leaving the field without a change).
- P5 Nothing else changes: the templates window keeps its check once per window (CS6), the group stays Windows-only,
  no new texts (the existing "checking", "met" and the messages of LegacyCSharpTexts).
- P6 README (settings, Legacy C# Support). The owner's check by hand is part of the big Windows check (CS7).

## Tests
Core, stfu-testkit `LegacyCSharpSupportTest` (fakes):
1. `check(caller, folder)` checks the given folder, not the saved one (the fake runtime records the folder).
2. It does not save the folder: `folder(caller)` still gives the saved one.
3. It needs EDIT_SCRIPTS: a caller without it is refused (`PermissionEnforcement`), as `saveFolder`.

UI model, stfu-adapter-ui `SettingsModelTest` (fake port, manual executors):
4. A folder entered in the group is checked: the result shows "checking", then the check's answer for that folder.
5. The same folder as the one checked last is not checked again.
6. Two folders entered one after the other: the answer for the first, arriving after the second was entered, is
   dropped; the result shows the second's answer.
7. Where the group is not available (not Windows, or no port), entering a folder checks nothing.

UI view, stfu-adapter-ui `SettingsControllerTest` (the loaded settings view):
8. A folder chosen with "Durchsuchen..." (fake chooser) is checked at once.
9. A typed folder is not checked while typing; it is checked once when the field loses the focus, and on Enter.
   Found while writing it: Enter saves the dialog (Enter starts the main button), so the Enter part is open (Q385);
   the test checks the focus part.
