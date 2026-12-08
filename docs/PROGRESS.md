# Progress
Last session: 2026-12-08, step C1 done (tag step-C1), merged into main.
core.domain: Account(id); SingleAccountPolicy.mayConnect (first account yes,
re-authorize the connected one yes, a second one no) is the only place of the
single-account restriction (README "Accounts" says how to lift it).
Template(id, accountId) and QueueEntry(accountId, templateId, videoFile) are
minimal on purpose: C4 adds the template fields, C3 ids, states, versions.
QueueEntry.forTemplate takes the account of the template (spec/06 rule 1).
Interpretation: C4 "owning account derived from the template" is the
watch directory's account (AddWatchPath still takes accountId explicitly).
Testkit: TestAccounts.A/B, used by all tests. The policy has no caller yet;
sign-in (authorization slice) will use it.
Last run: mvn clean verify on main green: 30 unit tests (13 testkit, 17 app), 4 ITs.
Next step: C2 (results, errors, events, caller context).
