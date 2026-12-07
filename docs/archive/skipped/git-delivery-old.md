## Step-by-step delivery and git history
The application is built up slowly, in small steps, and the git history tells
that story. I want to follow along and review it step by step.

Repository:
- The new application lives in its own, new git repository (a new directory,
  separate from the C# source). Never modify the C# source and never copy it
  into the new repository. Create the repository as part of the first slice
  (the walking skeleton), after I have approved the plan.
- Before the first commit, check that git is installed and that a user name and
  e-mail address are configured. If not, ask me. Do not invent an identity and
  do not change the global git configuration.
- Default branch: main.
- First commits (adapt as needed, and list the planned ones in the plan):
  repository setup (.gitignore, .gitattributes, README skeleton), then the
  Maven skeleton, then the first behavior of the walking skeleton, then the
  architecture tests one by one, then the CI workflow. Add a license file only
  after I have chosen a license. Ask me which license to use and do not choose
  one yourself.
- .gitignore covers build output (target/), IDE and operating system files,
  local configuration, database files (SQLite databases and backups), logs,
  jlink runtimes, installers and executables, and anything that contains
  secrets. .gitattributes fixes line endings so the repository works on
  Windows, Linux and macOS (for example LF for source files and shell scripts,
  CRLF for .bat files) and marks binary files.

Commits:
- Small and atomic: one logical change per commit. A commit is EITHER one
  red-green cycle (the test and the minimal production code that makes it
  pass) OR one refactoring OR one change to build, configuration, CI or
  documentation. Never mix these in one commit.
- Every commit leaves the repository in a working state: it compiles and all
  existing tests pass. Never commit a failing, skipped or disabled test (the
  red step is not committed on its own). I must be able to check out any
  commit, build it and run its tests.
- Commit as you go: after each green step or refactoring, not at the end of the
  slice. Never squash a slice into one big commit, and never hand me a slice as
  a single commit.
- Commit message format: an emoji, a type and a title, in English, and nothing
  else:
      <emoji> <type>: <title>
  - The emoji comes first and matches the type. Use exactly this mapping:
    ✨ feat, 🐛 fix, ✅ test, ♻️ refactor, 📦 build, 👷 ci, 📝 docs, 🔧 chore.
    The type is written as the plain lowercase word shown here.
  - There is NO scope: no parentheses, no area prefix. The title itself says
    what changed and, where the wording alone does not make it obvious, names
    the area (for example "resume interrupted upload from confirmed byte
    offset").
  - The title: imperative mood, starts with a lowercase letter, no trailing
    period. The whole first line, including the emoji and the type, is at most
    72 characters.
  - Example: ✨ feat: resume interrupted upload from confirmed byte offset
  - Additional details only if necessary: a short body after a blank line. Use
    it for the reason when it is not obvious, for behavior ported from the C#
    app (and every deliberate difference). Most commits need no body.
  - Nothing else: no scope, no footers or trailers of any kind (no issue
    references, no BREAKING CHANGE footer, no Co-authored-by or Signed-off-by
    lines, no tool or AI attribution), and no links.
- Before each commit, review what is staged (git status and git diff
  --staged). Only intended files, and no secrets (tokens, client secrets,
  passwords), database files, logs, generated artifacts or large binaries.
  Documentation changes, including README updates, go into the same commit as
  the change they describe.
- Commit only what you have actually verified: the tests must have run green
  before the commit (see the honesty rule).

Slices and branches:
- Each vertical slice is developed on its own short-lived branch named
  slice/<number>-<name> (for example slice/01-walking-skeleton), created from
  main. The main branch always builds and passes all tests.
- When a slice is done (see the definition of done in the working agreement),
  merge it into main WITHOUT squashing, so the individual commits stay in the
  history (a merge commit is fine). Tag main with slice-<number>-<name>.
- Never rewrite history that I have already seen. No force pushes, no rebasing
  of merged commits, no git reset --hard or other destructive commands on
  work I have seen, unless I ask. Tidying your own local, not yet merged
  commits of the current slice (for example fixing a typo in a message) is
  allowed.
- Do not create remotes, push or publish anything. I will do that myself.

Pace and checkpoints:
- Work step by step and stop at these checkpoints: (1) the plan (step 1 of How
  to work), (2) the test list at the start of each slice, (3) the end of each
  slice. At the end of a slice show me: the commits of the slice (git log
  --oneline for the slice branch), a short summary of the changes (git diff
  --stat against main), and the test report from the working agreement. Then
  WAIT for my go-ahead before starting the next slice. (I can tell you to
  continue without waiting.)
- Do not work on several slices at once, and do not jump ahead to features of
  later slices.

If you cannot run git:
- If your environment cannot run git commands, say so at the start. Then
  deliver each step as an ordered list of commits: the commit message, the
  files with their content for that commit, and the git commands I should run,
  in the order in which they would be committed. Never claim that a commit
  was made when it was not.

