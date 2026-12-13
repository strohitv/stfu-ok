# Progress
Last session: 2026-12-13, step E13a done (DEC Q122-Q131, J1-J8), tagged step-E13a.
Next: F1 UI foundation (first open step; E13b waits for G3).
E13a: core install is asynchronous (DOWNLOADING, then UPDATE_HANDED_OVER /
UPDATE_PENDING / UPDATE_FAILED events); notes fetched for the offer only.
New module stfu-adapter-updater: GitHubReleaseSource, HttpUpdateDownloader
(updates/ beside stfu.db), Ed25519UpdateVerifier, HelperUpdateInstaller
with update-windows.ps1 / update-macos.sh, ResourceReleaseNotes; wired in
UpdaterConfiguration (fakes @Primary in tests).
OWNER: create the release key (README "Release key and signing"), commit
only release-public-key.pem; until then every release is only a link.
No release notes file yet (release-notes/release-notes-de.html).
CI: WindowsHelperScriptIT and the updater ITs on Windows/macOS not seen yet.
Linux packages: .deb and .rpm in G2 (Q131). mvn clean verify: 1277 tests green.
