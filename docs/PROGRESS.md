# Progress
Last session: 2026-12-12, step E6c done (merged, tagged step-E6c). E7 Mail
notifications was started on step/e7-mail-notifications and blocked:
questions Q107-Q111 in docs/QUESTIONS.md (commit on the step branch, not
on main yet). Next: after the answers, record them in DECISIONS.md and
continue E7 on that branch.
Findings for E7: GoogleAuthorization already holds the global mail login
(withMail, scopes gmail.send openid email); README (E3) already documents
Google's rules (Testing: 7-day refresh tokens, 100 users; gmail.send is
sensitive, needs verification). MailNotificationPort/VideoNotification
(C14) carry no video id or channel title. Job error German texts do not
exist yet. Gmail's web client hides data: URI images (old mail used them).
Still open from E6: the refresh at start for every account is not wired.
mvn clean verify green at step-E6c (no code changed since).
