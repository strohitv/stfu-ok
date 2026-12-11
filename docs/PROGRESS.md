# Progress
Last session: 2026-12-11, steps E5b, E6a and E6b done, merged, tagged.
Next: E6c Categories and languages (DEC Q106).
E6b: GoogleUploadPort runs the THUMBNAIL step: thumbnails.set in one
request, no gzip, read through the step's limit; checked first without a
call: JPEG/PNG by the first bytes, 4 B to 50 MiB (Q103); a failed check,
400/413/403 are Rejected; the core maps a rejected THUMBNAIL step to the
new JobError.THUMBNAIL_REJECTED (Q104; its German text comes with the
other job error texts in the F views). New: a 429 ends any step as Failed
(retried later), not Rejected. New module stfu-adapter-image:
ImageIoThumbnailPreview behind ThumbnailPreviewPort (fit into the box,
transparent margins, null for missing/unreadable; WebP via TwelveMonkeys
3.15.3, pinned), bean in ImageConfiguration. mvn clean verify green
(unit 539+82+5+6+7+38+49+107+27, IT 63+7+31, none skipped).
