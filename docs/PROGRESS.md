# Progress
Last session: 2026-12-08, step A7 done (tag step-A7), merged into main.
Output: docs/analysis/07-notifications-updater-playlistservice-old.md:
notification settings, event triggers, desktop texts, mail subjects and
bodies; Updater release source (Drive folder, first zip), version compare,
download, helper executable with stfu.old backup, release notes; playlist
service client API, auth handover, pipeline step, port sketch for v1.
Key findings: mail and desktop use different trigger rules; mail shows the
English privacy name and does not escape description/tags; no download
integrity check and no rollback on a failed install; the update check
errors end silently as "no update" (answers A1 P4); the service password
and the OAuth client secret go to logs / to the service.
New for the owner: SC14 (Updater settings, options) and SC15
(notification rules) in docs/SPEC-CHANGES.md; none blocks A8.
No code, no tests in A7. Next step: A8 (data and German texts).
