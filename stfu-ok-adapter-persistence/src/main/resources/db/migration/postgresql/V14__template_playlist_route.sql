-- PS8 P2 (DEC Q281, Q288): one playlist per template; the route replaces "send to the playlist service", the old
-- separate service playlist and account go (they were never editable in stfu-ok).
ALTER TABLE template RENAME COLUMN send_to_playlist_service TO playlist_via_service;
ALTER TABLE template DROP COLUMN playlist_service_account_id;
ALTER TABLE template DROP COLUMN playlist_service_playlist_id;
ALTER TABLE template DROP COLUMN playlist_service_playlist_title;
