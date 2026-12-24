Do the next open step from docs/PLAN.md.

1. Read docs/PROGRESS.md and docs/DECISIONS.md. CLAUDE.md is already loaded.
2. Run git status and git branch. If the tree is not clean or a step branch
   is checked out, a previous session was cut off: inspect, finish or
   discard only what clearly belongs to that step (ask me if unsure), then
   continue that step.
3. Otherwise pick the first step in docs/PLAN.md marked [ ] whose
   dependencies are all [x]. Create its branch. Read only the files listed
   under "Read" for that step.
4. If you need a decision that is not in docs/DECISIONS.md, or something is
   unclear: add the question to docs/QUESTIONS.md, mark the step [!],
   commit, and stop.
5. If the step has "Gate: test list", write the detailed test list, show the
   whole list in the chat (not only a link or a summary), and wait for my OK. Then work through the items test-first, following
   CLAUDE.md. Tick each item in the commit that completes it. (Analysis
   steps write documents instead of code.)
6. When the step's "Done when" (CLAUDE.md plus the step) is met: mark the
   step [x] in a docs commit, merge the branch into main without
   squashing, and tag it.
7. Overwrite docs/PROGRESS.md with a handoff note (max 15 lines) and commit
   it on main.
8. Stop. Do not start another step. Report in 25 lines or fewer: the step,
   the commits of this session, the test results you actually saw, and open
   questions.

If you are running low on room or usage: stop at the last green commit,
update docs/PROGRESS.md, and tell me. Never leave a broken build committed.