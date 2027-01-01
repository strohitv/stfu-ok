-- E4b (SC16 (a), SC17): the detail fields changed since the last successful details step of a job.
CREATE TABLE upload_job_changed_detail (
    job_id BIGINT NOT NULL REFERENCES upload_job (id) ON DELETE CASCADE,
    field  TEXT   NOT NULL,
    PRIMARY KEY (job_id, field)
);
