# Progress
Last session: 2026-12-17, F5 blocked on Q166-Q174 (QUESTIONS.md); F4 done before (tag step-F4).
Next: owner answers Q166-Q174; record them in DECISIONS.md, then F5 (or F5a) with its test list.
F5 findings: templates are read-only in the core (no create/update/remove/duplicate/order);
watch_path.template_id has no ON DELETE; ScriptPort has no compile-only check;
RichTextFX 0.11.7 and its dependencies are in the local Maven repository (Q12).
No F5 branch exists (the empty one was deleted).
Owner decision R3: releases get the Google client from the GitHub Actions workflow (G).
Dev client file: ~/.local/share/stfu-ok/client_secret.json (outside the repo), passed with
--stfu.google.client-file; sign-in with it not yet tried.
German texts to review: paths.* (F4), queue.speedLimit* (F3c). No manual window run yet.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
