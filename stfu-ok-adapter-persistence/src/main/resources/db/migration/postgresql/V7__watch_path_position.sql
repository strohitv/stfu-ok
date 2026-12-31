-- F4 (DEC Q157): the order of the watched directories; existing entries keep their order (position = id), a new one goes to the end.
ALTER TABLE watch_path ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
UPDATE watch_path SET position = id;
CREATE INDEX watch_path_position ON watch_path (position);
