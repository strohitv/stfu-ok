# Progress
Last session: 2026-12-12, steps E6c and E7 done, merged, tagged.
Next: E8 Desktop notifications (Gate: test list).
E7 (answers Q107-Q112 in DECISIONS.md): GmailNotificationPort in
stfu-adapter-youtube sends with the global mail login on one background
thread ("mail-notifications"); failures logged at WARNING (event, file,
never receiver/token), no retry; close waits at most 30 s, counts dropped.
NotificationMailWriter (bundle i18n/mail, also jobError.* texts for F),
MimeMail (Jakarta Mail, inline PNG preview by Content-ID), GmailSender
(users.messages.send via GoogleAuthorization.withGmail). New: LogFile
post-processor puts logs/stfu-ok.log beside stfu.db (Q112); schema stays V4.
Still open: the refresh at start for every account (playlists, categories,
languages) is not wired; no production DesktopNotificationPort bean (E8).
mvn clean verify green (unit 553+89+5+6+7+38+49+129+27, IT 68+7+35).
