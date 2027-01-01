-- F2 (DEC Q143, M2): when a BROKE or QUOTA_REACHED job tries again, epoch milliseconds (Q68).
ALTER TABLE upload_job ADD COLUMN retry_at BIGINT;
