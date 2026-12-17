-- F8 (DEC Q199): the uploaded video's title; NULL for hand-added files and blank titles.
ALTER TABLE archive_entry ADD COLUMN title TEXT;
