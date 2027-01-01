-- PS8 P3: a queue entry keeps the playlist's route and the playlist service's task.
ALTER TABLE upload_job ADD COLUMN playlist_via_service BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE upload_job ADD COLUMN playlist_service_task_id BIGINT;
