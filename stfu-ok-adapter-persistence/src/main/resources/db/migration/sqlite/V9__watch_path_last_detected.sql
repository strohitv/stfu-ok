-- F4 (DEC Q159): the file the AutoUploader most recently queued from a watched directory, and when (epoch milliseconds, Q68).
ALTER TABLE watch_path ADD COLUMN last_detected_file TEXT;
ALTER TABLE watch_path ADD COLUMN last_detected_at BIGINT;
