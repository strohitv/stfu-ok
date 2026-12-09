# Progress
Last session: 2026-12-09, step C14 done (tag step-C14), after C13b.
C14 (ADD 7, SC15, DEC Q49): NotificationSettings on Template (old defaults)
copied to QueueEntry when queued (moved back: template's current ones);
NotificationService with outbound DesktopNotificationPort and
MailNotificationPort (fakes only, wired in the test context); VideoQueuing
notifies "found", UploadRoutine "started" (once, QueueEntry.uploadStarted),
"finished" and "failed" (before the events that may end the run).
For E7 (mail adapter): check Google's rules for the gmail.send permission
and document the impact (ADD 7); render escaped German HTML mails.
Persistence later must store notifications and uploadStarted on entries,
and the settings on templates.
Next by plan order: C15 Playlists core.
Last run: mvn clean verify green: 410 unit tests (391 testkit, 19 app), 12 ITs.
