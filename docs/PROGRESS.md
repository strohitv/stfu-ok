# Progress
Last session: 2026-12-17: step F6 (tag step-F6), fix/clock-system-zone (merged:
the clock bean is now Clock.systemDefaultZone(), DEC Q42a), step F7 (tag step-F7).
F7 CI: Linux, Windows and PostgreSQL green; macOS never got a runner (cancelled twice,
capacity); merged with the owner's OK for runner timeouts.
Next: F8 archive and ignore views.
F7: components/PlaylistTargetEditor+Model and NotificationSettingsEditor+Model (plain
values, for W3/W5 later); templates window tabs "Playlists" and "Benachrichtigungen";
playlists/ PlaylistsModel, playlists.fxml, PlaylistsDialogs (Verwalten > Playlists...).
TemplateEditModel now takes a PlaylistPort.
UI tests: components that a view embeds are made by its controller with the view's
bundle (pseudo-locale check); new FXML files go into the two inventory tests.
German texts to review: playlistTarget.*, notificationSettings.*, playlists.*, F6 texts.
Dev client file: ~/.local/share/stfu-ok/client_secret.json via --stfu.google.client-file.
OWNER (E13a): release key, release-notes-de.html.
