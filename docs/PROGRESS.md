# Progress
Last session: 2026-12-08, step A4 done (tag step-A4), merged into main.
Output: docs/analysis/04-upload-pipeline-old.md: pipeline objects, step
order, job states and transitions, queue runner (one upload at a time),
per-step retry, throttling (per stream, bytes/s), edits after upload;
resume storage and rules with problems R1-R9; constants table and the exact
quota-wait rule with worked examples (09:00 local + 1-59 min; Google resets
at midnight Pacific Time).
Key findings: queue.json is saved only on normal close (crash loses the
session); closing between video and thumbnail step re-uploads the video;
queue.json/archive.json contain token copies; retry counter reset never
fires; editing an unstarted job runs a lone step.
New in docs/SPEC-CHANGES.md: SC2-SC5 (owner decides; none blocks A5).
No code, no tests in A4. Next step: A5 (AutoUploader, template selection,
archive, run control, taskbar).
