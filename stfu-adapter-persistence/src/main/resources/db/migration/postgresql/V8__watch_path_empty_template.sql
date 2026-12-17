-- F4 (DEC Q164): a watched directory may use the empty default template, which is never stored (NULL).
ALTER TABLE watch_path ALTER COLUMN template_id DROP NOT NULL;
