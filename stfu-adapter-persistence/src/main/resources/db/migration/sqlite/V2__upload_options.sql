-- E4a (DEC B3, analysis/03 1.3): "made for kids" per template and per video, the insert options per video.
ALTER TABLE template ADD COLUMN made_for_kids BOOLEAN NOT NULL DEFAULT 0;
ALTER TABLE upload_job ADD COLUMN notify_subscribers BOOLEAN NOT NULL DEFAULT 1;
ALTER TABLE upload_job ADD COLUMN auto_levels BOOLEAN NOT NULL DEFAULT 0;
ALTER TABLE upload_job ADD COLUMN stabilize BOOLEAN NOT NULL DEFAULT 0;
ALTER TABLE upload_job ADD COLUMN made_for_kids BOOLEAN NOT NULL DEFAULT 0;
