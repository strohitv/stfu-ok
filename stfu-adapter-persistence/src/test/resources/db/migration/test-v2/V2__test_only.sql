-- Test only: a second schema version, to prove the backup before a migration.
ALTER TABLE app_setting ADD COLUMN note TEXT;
