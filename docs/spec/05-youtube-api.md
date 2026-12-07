## YouTube API access (official client library)
Replace the old hand-written YouTube HTTP code with Google's official client
library.

- Library: use the official Google API Client Library for Java for the
  YouTube Data API v3 (the YouTube service library together with Google's
  API client and OAuth client libraries). Use it from Kotlin. Check the
  current artifact names, versions and Google's current documentation and
  recommendations instead of relying on memory. The YouTube service library
  uses date-based revision versions, so pin exact versions and explain how
  they are updated. If you find an official Kotlin-specific or newer
  recommended alternative, compare it and propose it, but do not switch
  without asking.
- Do NOT port the old hand-written request and response classes. Treat the
  old code as documentation of behavior: which API calls it makes, which
  fields it sets, how it handles errors, retries and limits. Map each of these
  to the library, and list anything the library does not cover.
- Adapter boundary: all library usage lives in one YouTube adapter behind the
  upload and authorization ports. Ports use the application's own types
  (for example UploadRequest, UploadProgress, UploadResult and a small set
  of error types). Mapping between them happens only inside the adapter.
- Uploads:
  - Use the library's resumable upload support with a configurable chunk
    size.
  - Map the library's progress notifications to the progress event port.
  - Support pause/cancel and retry as far as the library and API allow.
  - Cover every field and option the old app sets on an upload (take the list
    from the C# source), for example title, description, tags, category,
    language, visibility, scheduling, thumbnail, playlists. Do not add new
    features.
- Resuming interrupted uploads (REQUIRED in this version; the old app already
  does it):
  - An interrupted upload must continue where it stopped instead of starting
    over. At minimum this covers: temporary network failures and timeouts
    during an upload (automatic, with backoff), pause and continue by the
    user, and an application restart or crash while an upload is in progress
    (the upload continues when the upload routine runs again).
  - Take the exact behavior of the old app from the C# source (what it
    stores, where, when it resumes, how it detects problems). Do not weaken
    it. Flag anything you change deliberately.
  - Mechanism (my understanding, which you must VERIFY against Google's
    current documentation): the resumable upload protocol provides a session
    URI per upload. After an interruption, the client asks the server how
    much data has arrived and continues from there. Sessions expire after a
    limited time. Check whether the Java client library can resume from a
    stored session URI after an application restart. If it cannot, implement
    the status check and continuation inside the YouTube adapter on top of the
    library's HTTP transport. All of this stays inside the adapter.
  - Port design: the adapter reports an opaque resume handle (plain string or
    bytes, no library types) through the progress events. The core persists it
    with the queue entry together with the account identifier, the confirmed
    byte count, the file size and modification time (or another fingerprint)
    and timestamps. To resume, the core passes the handle back to the upload
    port. The core must not know what the handle contains.
  - Before resuming, verify that the file is unchanged. If it changed, or if
    the session has expired or is unknown to the server, discard the handle
    and restart the upload from the beginning, with a clear status message.
    This must never be a hard failure.
  - Avoid duplicate videos: if an upload completed on the server but the
    application never received the result (for example a crash right at the
    end), the resume check must detect this and finish the entry correctly
    instead of uploading the file a second time. Check how the API behaves in
    this case and describe your design.
  - Persist the resume state after each confirmed chunk (or at a sensible
    interval) in a transaction, so it survives a crash.
  - The resume handle must never be logged, never be included in the JSON
    export, and never be returned by any port meant for other adapters.
  - Queue entries need clear states for this (for example uploading,
    interrupted and resumable, needs attention), and the UI shows them.
- Authorization:
  - Use the library's OAuth support for desktop applications (a loopback
    redirect with a local receiver is my understanding, but check Google's
    current recommendation). The OAuth client type is Desktop app.
  - The library's default token store writes tokens to a plain file. Do NOT
    use it. Implement the library's DataStore (or equivalent) abstraction on
    top of the credential store port, one separate entry per account, as
    described in the YouTube accounts section.
  - Refresh tokens automatically, and map expired or revoked authorization
    to the application's own "authorization required" error.
  - The app's OAuth client ID and secret must not be committed to the
    repository. Load them from configuration, and document how a developer
    supplies them. Note that a desktop app cannot keep a client secret truly
    confidential, and explain how you handle this.
- Errors: translate the library's exceptions (HTTP status codes, quota
  exceeded, authorization errors, invalid metadata, network failures,
  timeouts) into the application's own error types. Retry transient errors
  with exponential backoff and a maximum. Never retry quota exhaustion or
  invalid-request errors blindly. Error messages for users use message keys.
- Network: configure timeouts explicitly. Check that proxy settings of the
  operating system or JVM are respected, and propose how users can configure
  a proxy.
- Dependencies: the library brings transitive dependencies (HTTP, JSON and
  others) that may conflict with versions managed by Spring Boot. Check this
  and resolve conflicts deliberately (for example with Maven dependency
  convergence rules), and document the result.
- Tests: test the adapter without calling the real YouTube API, using the
  library's mock HTTP transport or a local stub server. Cover successful
  uploads, resumable chunk handling, quota errors, authorization failure,
  network failure and retries. Also cover the resume cases: a connection drop
  in the middle of a chunk, a restart between chunks, an expired session, a
  file that changed since the interruption, an upload that finished on the
  server but whose result was lost, errors during resume, and pause followed
  by continue. Provide an OPTIONAL integration test against the real API that
  is disabled by default, needs explicit credentials and never runs in CI. All
  other tests use fakes of the ports.

