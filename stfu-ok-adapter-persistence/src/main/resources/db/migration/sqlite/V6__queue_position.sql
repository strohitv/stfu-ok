-- F2b (DEC N1): the queue order; existing entries keep their order (position = id), a new one goes to the end.
ALTER TABLE upload_job ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
UPDATE upload_job SET position = id;
CREATE INDEX upload_job_position ON upload_job (position);
