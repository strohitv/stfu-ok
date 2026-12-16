# F3a Account views: proposed test list (waits for the owner's OK)

Builds on AccountPort (startSignIn, finishSignIn, cancelSignIn, signOut,
signOutMail, accounts) and the events ACCOUNT_SIGNED_IN / _OUT,
MAIL_SIGNED_IN / _OUT and SIGN_IN_FAILED (data "code"). No core change.

## Proposals
- P-a `AccountModel` (UI adapter, like QueueListModel): subscribes, then
  reads `accounts()`, then reads again on each account or mail event; port
  calls on the core executor, properties on the JavaFX thread. It holds
  the status bar texts and the menu enabling, and offers signOut and
  signOutMail.
- P-b A channel that is stored but not authorized (token gone, DEC A1)
  shows "Youtube: <title> (Anmeldung erforderlich)"; "Anmelden mit Google"
  is enabled for it (re-authorization, Q96), "Verbindung lösen" is not.
- P-c `SignInModel` per dialog: startSignIn(kind) gives the address; the
  dialog closes on ACCOUNT_SIGNED_IN (channel) or MAIL_SIGNED_IN (mail).
  On SIGN_IN_FAILED it closes and the German error text of the code is
  shown in a warning dialog; SIGN_IN_CANCELLED after "Abbrechen" or
  closing the window shows nothing. A refused start (for example
  GOOGLE_CLIENT_NOT_CONFIGURED) shows the error instead of the dialog.
- P-d As in the old app (MainForm.cs:277, :592), an information dialog
  after success: "Der Uploader wurde erfolgreich mit dem Account
  verbunden!" ("Account verbunden!") and after "Verbindung lösen": "Die
  Verbindung zum Youtube-Account wurde erfolgreich getrennt."
  ("Verbindung getrennt!"); no confirmation before signing out (the old
  app has none). For the mail login: "Der Mailversand wurde erfolgreich
  angemeldet." / "Der Mailversand wurde abgemeldet." (new texts).
- P-e Opening the browser is a UI-local seam `(String) -> Unit`; the app
  uses java.awt.Desktop.browse off the JavaFX thread. If that fails, the
  address stays in the read-only field to copy, plus a short German hint.
- P-f The sign-in dialog is a JavaFX Stage owned by the main view's
  window, WINDOW_MODAL, loaded from sign-in.fxml (controller from Spring).
- P-g "Datei" > "Einstellungen..." comes with F3b; F3a's "Datei" menu has
  only "Beenden", which closes the app like closing the window.

## AccountModel (unit, fake AccountPort and EventPort)
- A1 subscribes first, then reads the accounts; follows ACCOUNT_SIGNED_IN /
  _OUT and MAIL_SIGNED_IN / _OUT with a new read; ignores other events
- A2 without an account: "Youtube: nicht angemeldet", channel sign-in
  enabled, "Verbindung lösen" disabled, no link
- A3 with an authorized channel: title as link text, link
  https://www.youtube.com/channel/<channelId>, sign-in disabled, sign-out
  enabled; the view model carries the display name (spec/06 rule 12)
- A4 a stored but unauthorized channel (P-b)
- A5 mail login: "Mailversand: <address>" shown, mail sign-in disabled and
  sign-out enabled; without one the mail text is hidden, sign-in enabled
- A6 signOut calls the port with the authorized account's id, signOutMail
  the mail sign-out; port calls on the core executor, property changes on
  the JavaFX one
- A7 stop ends the subscription

## SignInModel (unit)
- S1 start(CHANNEL) / start(MAIL) calls startSignIn with the kind and
  shows the address
- S2 a refused start reports the German error and does not open
- S3 finish(address) calls finishSignIn with the pasted address (trimmed);
  an empty field does nothing
- S4 the matching success event closes the dialog and reports the success
  text (P-d); the event of the other kind does not
- S5 SIGN_IN_FAILED closes and reports the code's German text; after
  cancel, SIGN_IN_CANCELLED reports nothing
- S6 cancel (button or window close) calls cancelSignIn once
- S7 "Im Browser öffnen" hands the address to the browser seam; a failure
  shows the hint (P-e)

## Views (headless JavaFX)
- V1 main.fxml has the menu bar: "Datei" > "Beenden"; "Verwalten" >
  "Youtube-Account" > "Anmelden mit Google", "Verbindung lösen";
  "Verwalten" > "Mailversand" > "Anmelden mit Google", "Abmelden"; items
  bound to the model's enabling
- V2 the status bar below the tabs shows the model's texts; clicking the
  channel link hands its address to the browser seam
- V3 sign-in.fxml shows title ("Youtube-Account anmelden" /
  "Mailversand anmelden"), group "Anmeldung über einen externen Browser",
  the old explanation, "Folgenden Link öffnen:", read-only address, "Im
  Browser öffnen", "Adresse aus dem Browser einfügen", "Übernehmen",
  "Abbrechen"
- V4 "Beenden" calls the app's close action
- V5 the pseudo-locale test covers main.fxml and sign-in.fxml (only bundle
  texts); the i18n checks stay green

## App
- W1 the Spring context wires the main and sign-in controllers with the
  AccountPort, EventPort and the browser seam (startup IT stays green)
- W2 README section "Account views (step F3a)"
