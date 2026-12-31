-- F5 (DEC Q168, Q179): when a template was moved to the recycle bin (epoch milliseconds, Q68); NULL = not in the bin.
ALTER TABLE template ADD COLUMN removed_at BIGINT;
