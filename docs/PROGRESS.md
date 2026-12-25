# Progress
Last session: 2026-12-25: PS6, PS7a-c and PS8 done (tags step-PS6 .. step-PS8); owner away, asked for PS8, PS9a,
PS9b and PS10 in a row (Q321-Q332 all (a), test lists accepted). PS8 CI green on all four jobs at once.
PS8: Template.playlistViaService (migration 14 drops the old service playlist/account), VideoDetails.playlistViaService
and QueueEntry.playlistServiceTaskId (migration 15); core PlaylistTaskPort (channelOf/create/update/delete/state),
adapter ClientPlaylistTaskPort (PS6 client, stored PS7b connection), fake + contract; PlaylistServiceStep in the
UploadRoutine (create; follow changes: update, new task for another playlist, delete for direct/no playlist);
JobErrors PLAYLIST_SERVICE_NOT_SET_UP, PLAYLIST_SERVICE_CHANNEL_MISSING; route in the playlist target editor.
PS9a is under way on step/ps9a-user-service (module stfu-ok-playlistservice-setup: definitions, Linux/Mac/Windows
user service, state, manager start/stop, terminal question, question in control program and stfu-ok).
Next: finish PS9a, then PS9b (system service), then PS10 (JARs, ready files, server guide).
OWNER: revoke the Google API key in legacy-playlistservice/.../utils/ServiceUpdater.java:28.
Still open: Q260-Q262, Q264. Owner tasks: E13a release key (Q124), English notes (Q245). Main and tags not pushed.
