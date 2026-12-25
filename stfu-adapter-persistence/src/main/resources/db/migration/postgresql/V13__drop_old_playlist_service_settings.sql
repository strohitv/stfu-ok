-- PS7b P2: the settings of the old playlist service (host, port, user) are gone; the address replaces them.
DELETE FROM app_setting WHERE setting_key IN ('playlistService.host', 'playlistService.port', 'playlistService.user');
