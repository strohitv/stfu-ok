-- CS3 P3 (DEC X12): Legacy C# Support per template; off for every existing template.
ALTER TABLE template ADD COLUMN legacy_csharp BOOLEAN NOT NULL DEFAULT FALSE;
