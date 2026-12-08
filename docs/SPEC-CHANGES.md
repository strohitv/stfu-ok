# Spec changes (legacy source vs. docs/spec)
Each entry: where the legacy source contradicts or goes beyond docs/spec,
the source location, and a proposal. The owner decides; answers go to
docs/DECISIONS.md.

- [ ] SC1 (A1) spec/02-context.md says the old app talked to Google "without
  any Google library". True for YouTube and Gmail (hand-written HTTP in
  STFU.Lib.Youtube.Services and STFU.Lib.MailSender/MailSender.cs:31), but
  the Updater uses Google.Apis.Drive.v3 1.54.0 to find and download updates
  (STFU.Lib.Updater/VersionChecker.cs:72). Proposal: no behavior change; the
  spec sentence is only imprecise. Where releases come from in the new app
  stays open for A9 (DEC QL8).
