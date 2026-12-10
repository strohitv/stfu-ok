# Progress
Last session: 2026-12-10, step E3 YouTube authorization done, merged, tagged
step-E3. Next: the first open step in docs/PLAN.md (E4 YouTube upload).
E3: new module stfu-adapter-youtube (pinned Google libraries, enforcer
convergence; guava and error_prone pinned). Core: AuthorizationPort (fake
and contract), AccountPort/AccountService (sign-in, pasted address, cancel,
sign-out, overview; SingleAccountPolicy; events ACCOUNT_SIGNED_IN/OUT,
MAIL_SIGNED_IN/OUT, SIGN_IN_FAILED). Adapter: GoogleAuthorization with PKCE
and an own LoopbackReceiver (DEC Q101), tokens via CredentialDataStore,
withYouTube/withMail for E4, timeouts 20/60 s, OS proxies at startup.
Decisions of E3: Q94-Q101 and A1-A5 in DECISIONS.md.
Open: no real-API test yet (E4, A3); a 401 with a valid token is unmapped.
Last run: mvn clean verify green (unit 523+82+5+7+36+49+41+27,
IT 63+7+27, none skipped). Windows/macOS CI result still to be seen.
