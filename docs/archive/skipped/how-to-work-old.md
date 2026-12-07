## How to work
1. First, DO NOT write application code and do not create the repository yet.
   Read the C# source and produce:
   - an inventory of features, classes and external dependencies,
   - an inventory of all YouTube API operations the old app performs through
     its hand-written HTTP code (endpoints, methods, fields, scopes, retry
     and error handling, quota-saving tricks, workarounds), with the
     corresponding call in Google's client library for each, and a list of
     anything the library does not cover,
   - a description of how the old app resumes uploads: what it stores and
     where, when it resumes (network failure, pause, restart), how it detects
     changed files and expired sessions, how it avoids duplicate videos, and
     its known problems,
   - a description of how the old AutoUploader and directory monitoring work:
     which Windows mechanism is used, which events and filters, how videos
     are recognized, how write access is checked, how duplicates are avoided,
     whether it also rescans directories periodically, what happens on
     errors, and which information scripts receive about a file,
   - a description of how the old app handles the YouTube account: the
     authorization flow, where tokens are stored, how expiry and errors are
     handled, and how templates currently relate to the account,
   - a description of how a template is chosen for a file today (if at all),
   - a description of how the old app shows progress in the taskbar, if it
     does,
   - any command line arguments, startup parameters or unattended modes that
     the old app supports,
   - a list of all existing windows, dialogs and reusable UI parts of the C#
     app, with a proposed FXML view/controller or custom component for each,
   - a table of every function the UI triggers, with the inbound port that
     should serve it (to prove the core is UI-independent),
   - an inventory of all data the app currently stores in JSON files, with a
     proposed relational schema for it (including accounts, templates,
     AutoUploader entries, the record of processed files and the upload
     resume state),
   - an inventory of all user-visible German texts in the C# app (including
     resource files and hardcoded strings), with a proposed key scheme for
     the message bundle,
   - a mapping of .NET libraries and APIs to JVM equivalents,
   - a proposed package/module structure following the hexagonal layout,
     including the proposed Maven module split and the run mode concept,
   - a test strategy: which kinds of tests and tools per module, how unit and
     integration tests are separated in Maven, and a first draft of the test
     lists for the walking skeleton and the next two slices,
   - a git plan: the repository layout, the proposed contents of .gitignore
     and .gitattributes, the branch and tag names for the first slices, the
     first ten or so planned commits of the walking skeleton with their
     messages (in the commit message format above), and the question which
     license I want (do not choose one),
   - a list of risks and open questions (including those for the web
     frontend, remote API and command line interface preparation, and the
     safety rescan questions).
2. Wait for my feedback on that plan.
3. Then implement in small vertical slices, using step-by-step TDD and the git
   workflow described above (for example: walking skeleton with build and CI,
   domain model including accounts, database and migrations, i18n
   infrastructure, YouTube authorization and credential store, YouTube upload
   adapter including resume, script runtime, template selection, directory
   monitoring and AutoUploader including the safety rescan, UI, taskbar
   progress). Start each slice with its test list. Commit after every green
   step and every refactoring. After each slice, report as described in the
   working agreement and the checkpoints, explain how to run and test it, and
   wait for my go-ahead.

