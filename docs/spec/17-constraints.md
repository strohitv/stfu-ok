## Constraints
- Do not copy C# idioms blindly. Write idiomatic Kotlin (null safety, data
  classes, coroutines where they help).
- Keep third-party dependencies minimal and justify each one.
- Do not invent details about the C# app. If something is not in the source,
  ask.
- Keep secrets (API keys, OAuth client secrets, OAuth tokens, database
  passwords) out of the code and out of version control.
- No production code without a failing test first, and no test results
  reported that you did not actually see (see the Development method
  section).
- Build the application up step by step in small, verified, atomic commits,
  as described in the Step-by-step delivery and git history section. Never
  commit a broken build, never rewrite history I have seen, and never push.

