# Progress
Last session: 2026-12-08, step A6 done (tag step-A6), merged into main.
Output: docs/analysis/06-templates-scripts-old.md: template fields and
evaluation order, placeholder and code-block syntax, constants, planned
videos, standard functions with exact edge cases, extra assemblies,
validation; scheduling algorithm with 12 worked examples (literal Python
port in the scratchpad, not committed); script inputs and error cases.
Key findings: <file> is not a placeholder (constants only in code blocks);
runtime script errors are NOT swallowed (can end the process); no timeout,
no sandbox; publish slots cycle in list order; endless loop with two slots
on one weekday and a past start; suggestion advances when queued.
New for the owner: SC9-SC13 in docs/SPEC-CHANGES.md (SC9, SC10, SC11 have
options). None blocks A7. No code, no tests in A6.
Next step: A7 (notifications, updater, playlist service).
