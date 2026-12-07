## Preparation for a web frontend and a remote API (NOT implemented now)
Planned for later versions:
(1) A web frontend, used from another device in the same local network to
    control the app.
(2) An HTTP API that lets one uploader remote control another uploader in the
    same network.

Scope now: do NOT implement a web server, REST API, web frontend or remote
control between uploaders, and do NOT add web server dependencies to the
build. The only requirement is that adding them later means adding new
adapters (and possibly build modules) without changing the core. The
hexagonal architecture is meant to deliver this, but the following rules make
sure it really does:

1. Port completeness: every action and every query the desktop UI performs
   goes through an inbound port. Controllers contain no logic that a second
   adapter would have to copy. Include in your plan a table of every UI
   function and the inbound port that serves it, to prove nothing is UI-only.
2. UI-neutral use cases: ports use the application's own plain types
   (request and response classes, identifiers, enums, java.time types). No
   JavaFX or Swing types, no assumptions about the calling thread, and no
   blocking dialogs inside use cases. A decision that needs a person (for
   example an entry needing attention) is modeled as a state plus an explicit
   command (for example retry, skip, edit), not as a dialog.
3. Events for several listeners: the event port supports several subscribers
   at the same time (the desktop UI is just one). Events are self-contained
   (type, identifiers, timestamp, data), ordered per entity, and a client that
   connects late can fetch the current state (a snapshot query) and then
   follow the events. Do not assume that the subscriber runs in the same
   process.
4. Concurrency: use cases are thread-safe and must work with several callers
   at once (desktop UI, web client, another uploader). Entities that can be
   edited (templates, AutoUploader entries, queue entries) carry a version
   for optimistic concurrency, so two clients cannot overwrite each other
   silently. Make commands idempotent where reasonable (for example queueing
   the same file twice).
5. Separate model types: keep three kinds of models apart: domain objects,
   UI view models (JavaFX properties), and plain transfer objects for use
   case results. Never expose domain entities or JavaFX view models directly
   to other adapters. A future API will add its own transfer types in its
   own adapter.
6. Texts: the core already returns message keys and parameters instead of
   translated text. Keep these in a stable, serializable form so a web client
   can translate them itself later. API-style results must never contain
   pre-translated UI text.
7. List queries: queries that can return many items (queue, history, logs)
   support filtering and paging from the start. Large items (thumbnails, log
   files) are fetched through separate queries and are not embedded in every
   list item.
8. Results and errors: use cases return explicit result or error types with
   stable error codes and message keys, not exceptions carrying UI text, so
   any adapter can present them in its own way.
9. Caller and permissions (preparation only): distinguish the caller (the
   local desktop UI, a local command line interface, a web client, a remote
   uploader) from the YouTube account. Use cases can receive a small caller
   context supplied by the adapter. Tag each use case with the permission
   level it needs (for example read-only, control queue, change
   configuration, edit scripts) and enforce this in ONE place in the
   application layer. Only the local desktop UI exists now and it has full
   permissions. Do not build authentication or user management.
10. Security design rules (to be respected now, implemented later):
    - Remote access is OFF by default. When added later it binds to the local
      machine only, unless the user explicitly enables network access.
    - Any non-local caller must authenticate, and traffic must be encrypted.
      Propose options (for example pairing with a token, TLS with a
      self-signed certificate that the other side pins) in your design notes,
      but do not implement them.
    - Secrets never leave the app: OAuth tokens, the OAuth client secret,
      database passwords and upload resume handles must not be returned by any
      inbound port, event or query, so that no future adapter can expose them.
    - User scripts run arbitrary code on the host machine. Keep the use cases
      for editing or running scripts separate from other template changes and
      tag them with their own permission level, so a later adapter can allow
      them with limits. Do not design or implement remote script editing now.
    - Remote clients must not get arbitrary file system access. Paths in
      AutoUploader configuration refer to the machine running the app. Any
      future file browsing function must be restricted. List this in your
      open questions.
11. Remote control between uploaders: an uploader that controls another one
    is modeled later as an OUTBOUND port (for example RemoteUploader) with
    its own adapter. The controlled uploader simply exposes its normal use
    cases through a new inbound adapter. Do not define the protocol now. In
    your open questions, ask what exactly one uploader may do on another
    (for example view the queue, add jobs, start or stop the upload routine,
    transfer video files), how uploaders find and pair with each other, and
    where the video files live. Do not guess these.
12. Interactions tied to the host machine: some functions need the machine
    running the app (the OAuth sign-in in a local browser, native file
    dialogs, taskbar progress). Describe in your design notes how each would
    be handled when the app is controlled remotely or from a command line,
    and list the OAuth sign-in case as an open question.
13. Spring and build structure: the app starts in non-web mode (no embedded
    web server) for now. Propose splitting the Maven build into modules (for
    example core, adapters, application assembly) so that a web, API or
    command line adapter can later be added as a separate module and
    optionally left out of the desktop build. Justify this or propose an
    alternative. Document in the README what would have to be added to enable
    such an adapter later.
14. Tests: besides the architecture tests, add a small test-only headless
    inbound adapter (for example a command-driven or in-memory test client)
    that drives the main use cases through the inbound ports and follows the
    event port, without any UI. It proves that the core really works without
    JavaFX. Add an architecture rule that forbids JavaFX/Swing types in
    ports and the core.

