-- Test only: a schema version after every real one, to prove the backup before a migration.
ALTER TABLE app_setting ADD COLUMN note TEXT;
