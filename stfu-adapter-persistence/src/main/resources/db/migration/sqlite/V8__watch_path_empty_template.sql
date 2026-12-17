-- F4 (DEC Q164): a watched directory may use the empty default template, which is never stored (NULL).
-- SQLite cannot drop NOT NULL, so the table is rebuilt with the same columns, keys, data and index.
CREATE TABLE watch_path_new (
    id                 INTEGER PRIMARY KEY,
    account_id         TEXT    NOT NULL REFERENCES account (id),
    template_id        BIGINT  REFERENCES template (id),
    directory          TEXT    NOT NULL,
    filter_patterns    TEXT    NOT NULL,
    search_recursively BOOLEAN NOT NULL,
    include_hidden     BOOLEAN NOT NULL,
    inactive           BOOLEAN NOT NULL,
    search_order       TEXT    NOT NULL,
    move_after_upload  BOOLEAN NOT NULL,
    move_target        TEXT,
    position           BIGINT  NOT NULL DEFAULT 0,
    UNIQUE (account_id, directory)
);
INSERT INTO watch_path_new (id, account_id, template_id, directory, filter_patterns, search_recursively, include_hidden,
    inactive, search_order, move_after_upload, move_target, position)
SELECT id, account_id, template_id, directory, filter_patterns, search_recursively, include_hidden,
    inactive, search_order, move_after_upload, move_target, position
FROM watch_path;
DROP TABLE watch_path;
ALTER TABLE watch_path_new RENAME TO watch_path;
CREATE INDEX watch_path_position ON watch_path (position);
