-- Schema version 1 for SQLite (spec/11, spec/06 rule 5, analysis/08 1.2, DEC Q67-Q72).
-- Portable subset only, so that db/migration/postgresql can give the same logical schema (D2):
-- TEXT, INTEGER, BIGINT, BOOLEAN; points in time as epoch milliseconds (BIGINT); wall-clock times as ISO
-- text; enums as TEXT without CHECK (the adapter rejects unknown names). Differences to PostgreSQL: the
-- generated ids (INTEGER PRIMARY KEY here, an identity column there).
-- No secrets: tokens and passwords live in the credential store. Never edit this file once applied.

CREATE TABLE account (
    id              TEXT PRIMARY KEY,
    channel_id      TEXT,
    title           TEXT    NOT NULL,
    region          TEXT,
    mail_permission BOOLEAN NOT NULL
);

CREATE TABLE template (
    id                              INTEGER PRIMARY KEY,
    account_id                      TEXT    NOT NULL REFERENCES account (id),
    name                            TEXT    NOT NULL,
    title                           TEXT    NOT NULL,
    description                     TEXT    NOT NULL,
    tags                            TEXT    NOT NULL,
    thumbnail_path                  TEXT    NOT NULL,
    category_id                     INTEGER NOT NULL,
    default_language                TEXT    NOT NULL,
    privacy                         TEXT    NOT NULL,
    license                         TEXT    NOT NULL,
    embeddable                      BOOLEAN NOT NULL,
    public_stats_viewable           BOOLEAN NOT NULL,
    notify_subscribers              BOOLEAN NOT NULL,
    auto_levels                     BOOLEAN NOT NULL,
    stabilize                       BOOLEAN NOT NULL,
    should_publish_at               BOOLEAN NOT NULL,
    next_upload_suggestion          TEXT,
    add_to_playlist                 BOOLEAN NOT NULL,
    playlist_id                     TEXT,
    send_to_playlist_service        BOOLEAN NOT NULL,
    playlist_service_account_id     BIGINT,
    playlist_service_playlist_id    TEXT    NOT NULL,
    playlist_service_playlist_title TEXT    NOT NULL,
    expert_mode                     BOOLEAN NOT NULL,
    preparation_script              TEXT    NOT NULL,
    cleanup_script                  TEXT    NOT NULL,
    extra_jars                      TEXT    NOT NULL,
    mail_receiver                   TEXT    NOT NULL
);
CREATE INDEX template_account ON template (account_id);

CREATE TABLE template_notification (
    template_id BIGINT  NOT NULL REFERENCES template (id) ON DELETE CASCADE,
    event       TEXT    NOT NULL,
    desktop     BOOLEAN NOT NULL,
    mail        BOOLEAN NOT NULL,
    PRIMARY KEY (template_id, event)
);

CREATE TABLE template_publish_time (
    template_id BIGINT  NOT NULL REFERENCES template (id) ON DELETE CASCADE,
    position    INTEGER NOT NULL,
    day_of_week INTEGER NOT NULL,
    time_of_day TEXT    NOT NULL,
    skip_days   INTEGER NOT NULL,
    PRIMARY KEY (template_id, position)
);

CREATE TABLE planned_video (
    id          INTEGER PRIMARY KEY,
    template_id BIGINT  NOT NULL REFERENCES template (id) ON DELETE CASCADE,
    position    INTEGER NOT NULL,
    name        TEXT    NOT NULL,
    UNIQUE (template_id, position)
);

CREATE TABLE planned_video_field (
    planned_video_id BIGINT  NOT NULL REFERENCES planned_video (id) ON DELETE CASCADE,
    position         INTEGER NOT NULL,
    field_name       TEXT    NOT NULL,
    field_value      TEXT    NOT NULL,
    PRIMARY KEY (planned_video_id, position)
);

CREATE TABLE watch_path (
    id                 INTEGER PRIMARY KEY,
    account_id         TEXT    NOT NULL REFERENCES account (id),
    template_id        BIGINT  NOT NULL REFERENCES template (id),
    directory          TEXT    NOT NULL,
    filter_patterns    TEXT    NOT NULL,
    search_recursively BOOLEAN NOT NULL,
    include_hidden     BOOLEAN NOT NULL,
    inactive           BOOLEAN NOT NULL,
    search_order       TEXT    NOT NULL,
    move_after_upload  BOOLEAN NOT NULL,
    move_target        TEXT,
    UNIQUE (account_id, directory)
);

CREATE TABLE upload_job (
    id             INTEGER PRIMARY KEY,
    account_id     TEXT    NOT NULL REFERENCES account (id),
    template_id    BIGINT REFERENCES template (id) ON DELETE SET NULL,
    version        BIGINT  NOT NULL,
    video_file     TEXT    NOT NULL,
    video_file_key TEXT    NOT NULL,
    state          TEXT    NOT NULL,
    skipped        BOOLEAN NOT NULL,
    video_id       TEXT,
    error          TEXT,
    notice         TEXT,
    move_target    TEXT,
    runs_cleanup   BOOLEAN NOT NULL,
    upload_started BOOLEAN NOT NULL,
    mail_receiver  TEXT    NOT NULL,
    title          TEXT    NOT NULL,
    description    TEXT    NOT NULL,
    category       TEXT,
    language       TEXT,
    license        TEXT,
    privacy        TEXT,
    publish_at     BIGINT,
    embeddable     BOOLEAN,
    public_stats   BOOLEAN,
    thumbnail      TEXT,
    playlist_id    TEXT
);
CREATE INDEX upload_job_account ON upload_job (account_id);
CREATE INDEX upload_job_video_file_key ON upload_job (video_file_key);

CREATE TABLE upload_job_tag (
    job_id   BIGINT  NOT NULL REFERENCES upload_job (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    tag      TEXT    NOT NULL,
    PRIMARY KEY (job_id, position)
);

CREATE TABLE upload_job_notification (
    job_id  BIGINT  NOT NULL REFERENCES upload_job (id) ON DELETE CASCADE,
    event   TEXT    NOT NULL,
    desktop BOOLEAN NOT NULL,
    mail    BOOLEAN NOT NULL,
    PRIMARY KEY (job_id, event)
);

CREATE TABLE upload_job_done_step (
    job_id BIGINT NOT NULL REFERENCES upload_job (id) ON DELETE CASCADE,
    step   TEXT   NOT NULL,
    PRIMARY KEY (job_id, step)
);

-- Resume state (spec/05, spec/11): never exported, never logged; written with its job in one transaction.
CREATE TABLE upload_resume (
    job_id          BIGINT PRIMARY KEY REFERENCES upload_job (id) ON DELETE CASCADE,
    resume_handle   TEXT   NOT NULL,
    confirmed_bytes BIGINT NOT NULL,
    file_size       BIGINT NOT NULL,
    file_modified   BIGINT NOT NULL,
    updated_at      BIGINT NOT NULL
);

-- No uniqueness per file: a duplicate that was queued anyway (DEC Q59) is archived again.
CREATE TABLE archive_entry (
    id             INTEGER PRIMARY KEY,
    account_id     TEXT   NOT NULL REFERENCES account (id),
    template_id    BIGINT REFERENCES template (id) ON DELETE SET NULL,
    video_file     TEXT   NOT NULL,
    video_file_key TEXT   NOT NULL,
    archived_at    BIGINT NOT NULL
);
CREATE INDEX archive_entry_account ON archive_entry (account_id);
CREATE INDEX archive_entry_video_file_key ON archive_entry (video_file_key);

CREATE TABLE youtube_playlist (
    account_id   TEXT    NOT NULL REFERENCES account (id),
    playlist_id  TEXT    NOT NULL,
    position     INTEGER NOT NULL,
    title        TEXT    NOT NULL,
    published_at BIGINT,
    PRIMARY KEY (account_id, playlist_id)
);

CREATE TABLE youtube_category (
    account_id  TEXT    NOT NULL REFERENCES account (id),
    ui_language TEXT    NOT NULL,
    category_id TEXT    NOT NULL,
    title       TEXT    NOT NULL,
    assignable  BOOLEAN NOT NULL,
    PRIMARY KEY (account_id, ui_language, category_id)
);

-- Not account-owned: the same for everyone.
CREATE TABLE youtube_language (
    ui_language TEXT NOT NULL,
    language_id TEXT NOT NULL,
    hl          TEXT NOT NULL,
    name        TEXT NOT NULL,
    PRIMARY KEY (ui_language, language_id)
);

-- Application settings as key and text value (analysis/08 1.2); the database choice is not here.
CREATE TABLE app_setting (
    setting_key   TEXT PRIMARY KEY,
    setting_value TEXT NOT NULL
);
