-- F5 (DEC Q167): the order of the templates; existing ones keep their order (position = id), a new one goes to the end.
ALTER TABLE template ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
UPDATE template SET position = id;
CREATE INDEX template_position ON template (position);
