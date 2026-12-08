# Progress
Last session: 2026-12-08, step C4 done (tag step-C4), merged into main.
Answers Q25-Q27 (C4 reads analysis/06; per-OS case rule injected; exact
filters) and Q28 (test list) are in DECISIONS.
Template: all fields of analysis/06 1.1 as data with old defaults;
Template.empty(account) = empty default (id 0). Notifications follow in C14.
PathRules (WINDOWS/MACOS case-insensitive, LINUX case-sensitive, separators):
exact ";" filters with * and ?. TemplateSelection: old distance rule, SC6
(outside never matches), tie = earlier directory. TemplateSelector
(core.application): template of the closest directory, else empty template
for the caller's fallback account (also when the template is gone).
WatchPath: 8 search orders, moveTarget, recursive/hidden coupling.
Not done (DEC Q28g): saving/deleting templates; WatchPathView lacks moveTarget.
Next by plan order: C5 (depends C3b, C4). Open questions: none.
Last run: mvn clean verify green: 137 unit tests (118 testkit, 19 app), 8 ITs.
