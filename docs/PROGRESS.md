# Progress
Last session: 2026-12-08, step A2 done (tag step-A2), merged into main.
Output: docs/analysis/02-ui.md: 18 windows/dialogs (W1-W18) and 7 controls
(C1-C7) with FXML view or fx:root component proposals, five shared
components, the StandardUploader stub, 51 UI functions (U1-U51) mapped to 13
proposed inbound ports plus an outbound event port.
Q1 (StandardUploader) was answered in QUESTIONS.md; I transcribed it into
DECISIONS.md: no separate StandardUploader, manual upload = add-videos
dialog + queue. This replaces V1-ADDENDUM section 9.
Findings: UploaderControl is dead code; scheduled publish only for
"Privat"; notify/auto-levels/stabilize only for new uploads; privacy text
differs ("Nicht sichtbar" vs "Nicht gelistet").
No open questions. No README yet (B1). No code, no tests in A2.
Next step: A3 (YouTube operations, accounts, playlists, Gmail).
