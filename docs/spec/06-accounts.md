## YouTube accounts (single account now, multi-account ready)
Terminology: "account" means a YouTube/Google account that videos are uploaded
to, and that the app is authorized for. It does NOT mean an application user.
Managing application users is out of scope.

Behavior in this version:
- Exactly one account is supported. The user signs in once (first run or
  settings), sees which account is connected, and can sign out or
  re-authorize. Handle expired or revoked authorization with a clear message
  and a way to sign in again.
- Use the authorization flow that is appropriate for desktop applications.
  Check Google's current recommendations instead of assuming.

Rules that prepare for multiple accounts (all of these are mandatory, even
though the UI only handles one account for now):
1. Domain model: introduce an Account concept with its own identifier.
   Templates belong to exactly one account. Queue entries, uploads and
   upload history carry the account identifier. The account of a queue entry
   is derived from the selected template when the entry is created, and then
   stored with the entry.
2. No hidden "current user": do not use global state, singletons or static
   holders for the current account or its credentials. The account is passed
   explicitly through use cases and ports.
3. Account-aware ports: the upload port, the authorization port and the
   credential store all take an account identifier. Adapters must not assume
   a single account. The YouTube adapter must be able to hold separate
   authorized clients per account.
4. Credentials: store each account's tokens separately behind a credential
   store port. Do not store tokens in plain text in the database, in config
   files or in the repository. Compare options (for example the operating
   system's secure storage on Windows, macOS and Linux, versus an encrypted
   file as a fallback), recommend one, and justify the added complexity and
   dependencies. If an OS facility is unavailable at runtime, fall back
   cleanly and tell the user.
5. Database: from the first migration on, every account-owned table (for
   example templates, AutoUploader entries if they depend on templates,
   queue entries, upload history) has an account reference where it makes
   sense, with sensible foreign keys and uniqueness constraints scoped per
   account. Adding a second account later must not require schema rework.
6. Single-account restriction in one place: enforce "only one account" in a
   single, clearly marked policy component or setting, never in the schema
   or through scattered checks. Document exactly what to change to lift the
   restriction later.
7. Failure isolation: an authorization failure, quota problem or upload error
   for one account must only affect that account's entries and never stop
   processing for others. Design for this now and test it with fakes.
8. Quota: check the current YouTube Data API documentation on how quota is
   counted (my understanding is that it is tied to the application's API
   project and is shared by all accounts, but verify this and do not assume).
   Structure the upload queue and scheduler so quota handling and
   retry/backoff can be handled per project and per account later. Do not
   implement multi-account scheduling now.
9. Channels: one Google account can manage several YouTube channels. Check
   how the API determines the upload target, and model "account" and
   "channel" accordingly. List in your open questions whether an account in
   this app should mean a Google account or a channel.
10. Scripts: decide what read-only information about the account (for
    example display name) scripts may receive, based on what the C# script
    API offers today. Scripts must never receive credentials.
11. Imported data: when old JSON data is imported, all of it is assigned to
    the single default account.
12. UI: no account switcher yet. View models and components must be able to
    carry account information (such as a display name) so it can be shown
    later. All account-related texts use message keys.

