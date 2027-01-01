-- E6c (DEC Q106): categories and languages are cached per account and UI language, in the order the app shows them.
-- Only assignable categories are stored. Both tables were never written before this version, so they are recreated.
DROP TABLE youtube_category;
DROP TABLE youtube_language;

CREATE TABLE youtube_category (
    account_id  TEXT    NOT NULL REFERENCES account (id),
    ui_language TEXT    NOT NULL,
    position    INTEGER NOT NULL,
    category_id TEXT    NOT NULL,
    title       TEXT    NOT NULL,
    PRIMARY KEY (account_id, ui_language, category_id)
);

CREATE TABLE youtube_language (
    account_id  TEXT    NOT NULL REFERENCES account (id),
    ui_language TEXT    NOT NULL,
    position    INTEGER NOT NULL,
    language_id TEXT    NOT NULL,
    hl          TEXT    NOT NULL,
    name        TEXT    NOT NULL,
    PRIMARY KEY (account_id, ui_language, language_id)
);
