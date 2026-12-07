## Testing
- All tests are written test-first, as described in the Development method
  section. Write unit tests for the core and for adapters. Compare behavior
  against the C# version where possible.
- Add UI tests for key FXML views and components (for example with TestFX).
- Add architecture tests that forbid controllers from depending on anything
  except inbound ports and view models, and the core from depending on any
  framework, persistence, YouTube library, credential storage, file watching,
  console/terminal or UI classes. Also add a test or rule that forbids static
  or global holders of the current account.
- Multi-account readiness tests: although the UI supports one account, the
  core and persistence tests must use TWO fake accounts to prove that
  templates, queue entries and history are separated per account, that
  uploads are routed to the owner of the selected template, that repositories
  never return another account's data, and that a failure in one account does
  not affect the other.
- YouTube adapter tests as described in the YouTube API access section,
  including the resume cases. No test in the normal build may call the real
  YouTube API.
- Core tests for the resume flow with a fake upload port and a persisted
  queue: restart between chunks, changed file, expired session, and an upload
  that finished but whose result was lost.
- Directory monitoring and safety rescan tests as described in the
  AutoUploader section.
- Taskbar progress tests as described in the Taskbar progress section.
- Headless adapter test and display-less startup test as described in the
  sections on preparing for a web frontend, a remote API and a command line
  interface.

