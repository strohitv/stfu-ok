# Progress
Last session: 2026-12-17, steps F2b and F3a done (tags step-F2b, step-F3a); F3 split (DEC Q145-Q153).
Next: F3b settings view (Gate: test list; DEC Q149-Q151), or F3c speed limit (Q152).
F3a (UI only, no core change): main.fxml has a menu bar (Datei > Beenden; Verwalten >
Youtube-Account / Mailversand > Anmelden mit Google, Verbindung lösen / Abmelden) and a
status bar (Youtube: <channel link>, Mailversand: <address>). AccountModel follows
ACCOUNT_/MAIL_SIGNED_IN/_OUT; SignInModel + SignInDialogs (sign-in.fxml, window-modal
Stage) close on success or SIGN_IN_FAILED, cancel on close. Old info texts kept (O4).
Browser seam: SystemBrowser (java.awt.Desktop on a virtual thread). FxmlViews.loadWithController.
Two branch commits failed the stfu-app I18nQualityTest and were fixed before the merge
(fixup and amend on the unmerged branch). Always run the full mvn verify before a commit.
F3b: "Datei" > "Einstellungen..." goes into the existing menu bar.
Not done: no manual run of the window with a real Google sign-in.
OWNER (E13a): release key, release-notes-de.html. CI on Win/macOS unseen.
