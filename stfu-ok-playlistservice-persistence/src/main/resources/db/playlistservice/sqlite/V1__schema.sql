-- The playlist service's own database (PS3 P6, DEC Q290). Instants are epoch milliseconds, enums TEXT by name
-- (DEC Q68, Q69). AUTOINCREMENT: ids are never used again, so a token entry of an unlinked channel never belongs to
-- a new channel.
CREATE TABLE channel (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    youtube_channel_id TEXT NOT NULL UNIQUE,
    needs_sign_in BOOLEAN NOT NULL
);

-- No cascade: the core deletes a channel's tasks before the channel (PS2 P6).
CREATE TABLE task (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    channel_id INTEGER NOT NULL REFERENCES channel (id),
    video_id TEXT NOT NULL,
    playlist_id TEXT NOT NULL,
    due_at BIGINT NOT NULL,
    state TEXT NOT NULL,
    attempts INTEGER NOT NULL,
    version BIGINT NOT NULL,
    changed_at BIGINT NOT NULL,
    video_title TEXT,
    playlist_title TEXT,
    last_error_code TEXT,
    last_error_detail TEXT,
    not_public_since BIGINT,
    temporary_failures INTEGER NOT NULL,
    failing_since BIGINT
);

CREATE INDEX task_channel ON task (channel_id);
