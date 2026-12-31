package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.UpdateService
import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.InstallTiming
import ink.stroh.stfuok.core.port.inbound.InstallUpdate
import ink.stroh.stfuok.core.port.inbound.UpdateInstallation
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.core.port.inbound.UpdaterOptions
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget
import ink.stroh.stfuok.testkit.FakeReleaseSource.Companion.release
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Updater (ADD 10, analysis/07 2, DEC Q61-Q66, SC14). */








class UpdateServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val source = FakeReleaseSource()
    private val log = RecordingLogger()
    private val settings = InMemoryUpdaterSettingsRepository()
    private val adapters = FakeUpdateAdapters()
    private val events = EventBus(MutableClock())
    private val runs = FakeRunControl(events)
    private val installedNotes = ReleaseNotes("# 0.8.0", "https://example.org/v0.8.0/release-notes-de.md")
    private val service = UpdateService("0.8.0", source, settings, adapters, adapters, adapters, events, runs, { installedNotes }, log)

    private fun offered(tag: String) {
        source.releases += release(tag)
        service.check(caller).orFail()
    }

    private fun lastEvent(type: EventType) = events.snapshot(caller).orFail().lastOrNull { it.type == type }

    /** analysis/07 2.2, DEC Q61: the highest release above the installed version is offered with its notes; AC7 test 3: with their page. */
    @Test
    fun theHighestNewerReleaseIsOffered() {
        source.releases += listOf(release("v0.7.0"), release("v0.9.0"), release("v0.8.5"))

        assertEquals(UpdateOffer("0.9.0", mapOf("de" to ReleaseNotes("Neu in v0.9.0", "https://example.org/v0.9.0/page-de")), installable = true), service.check(caller).orFail())
    }


    /** DEC J2: only the notes of the offered release are fetched. */
    @Test
    fun onlyTheNotesOfTheOfferedReleaseAreFetched() {
        source.releases += listOf(release("v0.7.0"), release("v0.9.0"), release("v0.8.5"))

        service.check(caller).orFail()

        assertEquals(listOf("https://example.org/v0.9.0/release-notes-de.md"), source.fetchedNotes)
    }

    /** DEC J2: notes that cannot be fetched are left out and logged; the update is still offered. */
    @Test
    fun notesThatCannotBeFetchedAreLeftOut() {
        source.releases += release("v0.9.0")
        source.missingNotes += "https://example.org/v0.9.0/release-notes-de.md"

        val offer = service.check(caller).orFail()

        assertEquals(UpdateOffer("0.9.0", emptyMap(), installable = true), offer)
        assertEquals(
            listOf("WARNING Release notes https://example.org/v0.9.0/release-notes-de.md could not be fetched"),
            log.entries.filter { it.startsWith("WARNING") },
        )
    }

    /** DEC Q10: where the platform cannot install (Linux), the offer only points to the release. */
    @Test
    fun aNotifyOnlyReleaseIsOfferedWithItsLink() {
        source.releases += release("v0.9.0").copy(target = ReleaseTarget.NotifyOnly("https://example.org/releases/v0.9.0"))

        val offer = service.check(caller).orFail()!!

        assertEquals(false to "https://example.org/releases/v0.9.0", offer.installable to offer.link)
    }


    /** DEC Q61: drafts are skipped; a tag that is no version is skipped and logged. */
    @Test
    fun draftsAndTagsThatAreNoVersionAreSkipped() {
        source.releases += listOf(release("v1.0.0", draft = true), release("nightly"), release("v0.8.1"))

        assertEquals("0.8.1", service.check(caller).orFail()?.version)
        assertEquals(listOf("INFO Release tag nightly is no version, skipped"), log.entries.filter { "nightly" in it })
    }


    /** DEC Q61: pre-releases (by tag or flagged by the source) are offered only after the user opted in. */
    @Test
    fun preReleasesAreOfferedOnlyAfterOptingIn() {
        source.releases += listOf(release("v0.9.0-beta.1", preRelease = true), release("v0.8.5", preRelease = true), release("v0.8.1"))

        val before = service.check(caller).orFail()?.version
        settings.save(UpdaterSettings(includePreReleases = true))
        val after = service.check(caller).orFail()?.version

        assertEquals(listOf("0.8.1", "0.9.0-beta.1"), listOf(before, after))
    }


    /** analysis/07 2.2, DEC Q66: a failed check is logged only and offers nothing. */
    @Test
    fun aFailedCheckIsLoggedAndOffersNothing() {
        source.failing = "rate limit exceeded"

        assertEquals(null, service.check(caller).orFail())
        assertEquals(listOf("WARNING Update check failed: rate limit exceeded"), log.entries)
    }


    /** DEC Q66, ADD 10: an adapter that throws is caught like a failed check; it never reaches the caller. */
    @Test
    fun aThrowingSourceIsLoggedLikeAFailedCheck() {
        source.throwing = IllegalStateException("connection reset")

        assertEquals(null, service.check(caller).orFail())
        assertEquals(listOf("WARNING Update check failed: connection reset"), log.entries)
    }


    /** DEC Q63: an available update is logged; headless run modes only check, they never install. */
    @Test
    fun anAvailableUpdateIsLogged() {
        source.releases += release("v0.9.0")

        service.check(caller).orFail()

        assertEquals(listOf("INFO Update 0.9.0 available"), log.entries)
    }

    private fun failedCode() = lastEvent(EventType.UPDATE_FAILED)?.data?.get("code")

    /** ADD 10, DEC Q64, J1: with no run active the offered update is downloaded, verified, handed over; the app must exit. */
    @Test
    fun anOfferedUpdateIsDownloadedVerifiedAndHandedOver() {
        offered("v0.9.0")

        val installation = service.install(caller, InstallUpdate("0.9.0")).orFail()

        assertEquals(UpdateInstallation.DOWNLOADING, installation)
        assertEquals(
            listOf(
                "download https://example.org/v0.9.0.msi",
                "verify /downloads/v0.9.0.msi https://example.org/v0.9.0.sha256 https://example.org/v0.9.0.minisig",
                "install /downloads/v0.9.0.msi",
            ),
            adapters.calls,
        )
        assertEquals(mapOf("version" to "0.9.0"), lastEvent(EventType.UPDATE_HANDED_OVER)?.data)
    }

    /** DEC J1: the core thread does not wait for the download; the rest follows when the adapters report. */
    @Test
    fun theInstallAnswersAtOnceAndGoesOnWhenTheDownloadIsReported() {
        offered("v0.9.0")
        adapters.deferred = true

        val installation = service.install(caller, InstallUpdate("0.9.0")).orFail()
        val whileDownloading = adapters.calls.map { it.substringBefore(" ") }
        adapters.complete()

        assertEquals(UpdateInstallation.DOWNLOADING to listOf("download"), installation to whileDownloading)
        assertEquals(listOf("download", "verify", "install"), adapters.calls.map { it.substringBefore(" ") })
    }

    /** DEC J1: a second install during the download starts nothing new. */
    @Test
    fun aSecondInstallDuringTheDownloadStartsNoSecondDownload() {
        offered("v0.9.0")
        adapters.deferred = true
        service.install(caller, InstallUpdate("0.9.0")).orFail()

        val again = service.install(caller, InstallUpdate("0.9.0")).orFail()
        adapters.complete()

        assertEquals(UpdateInstallation.DOWNLOADING, again)
        assertEquals(1, adapters.calls.count { it.startsWith("download") })
    }

    /** ADD 10, DEC Q64, Q66: an update that fails verification is discarded, never installed, and announced. */
    @Test
    fun anUpdateThatFailsVerificationIsDiscardedAndNeverInstalled() {
        offered("v0.9.0")
        adapters.verificationFailing = "signature mismatch"

        service.install(caller, InstallUpdate("0.9.0")).orFail()

        assertEquals("UPDATE_VERIFICATION_FAILED", failedCode())
        assertEquals(listOf("download", "verify", "discard /downloads/v0.9.0.msi"), adapters.calls.map { if (it.startsWith("discard")) it else it.substringBefore(" ") })
        assertEquals(null, lastEvent(EventType.UPDATE_HANDED_OVER))
        assertEquals(listOf("WARNING Update 0.9.0 failed: signature mismatch"), log.entries.filter { it.startsWith("WARNING") })
    }

    /** analysis/07 2.3, DEC Q66: a failed download installs nothing and is announced. */
    @Test
    fun aFailedDownloadInstallsNothing() {
        offered("v0.9.0")
        adapters.downloadFailing = "connection lost"

        service.install(caller, InstallUpdate("0.9.0")).orFail()

        assertEquals("UPDATE_DOWNLOAD_FAILED", failedCode())
        assertEquals(listOf("download https://example.org/v0.9.0.msi"), adapters.calls)
        assertEquals(listOf("WARNING Update 0.9.0 failed: connection lost"), log.entries.filter { it.startsWith("WARNING") })
    }

    /** DEC Q64, Q66: a failed hand-over is announced; the app is not asked to exit. */
    @Test
    fun aFailedHandOverIsAnnouncedAndTheAppContinues() {
        offered("v0.9.0")
        adapters.installFailing = "installer did not start"

        service.install(caller, InstallUpdate("0.9.0")).orFail()

        assertEquals(mapOf("version" to "0.9.0", "code" to "UPDATE_INSTALL_FAILED"), lastEvent(EventType.UPDATE_FAILED)?.data)
        assertEquals(null, lastEvent(EventType.UPDATE_HANDED_OVER))
        assertEquals(listOf("WARNING Update 0.9.0 failed: installer did not start"), log.entries.filter { it.startsWith("WARNING") })
    }

    /** DEC Q66 (b): after a failure the offer stays, so "try again" installs it; nothing retries by itself. */
    @Test
    fun aFailedUpdateCanBeTriedAgain() {
        offered("v0.9.0")
        adapters.downloadFailing = "connection lost"
        service.install(caller, InstallUpdate("0.9.0"))
        adapters.downloadFailing = null

        service.install(caller, InstallUpdate("0.9.0")).orFail()

        assertEquals(2, adapters.calls.count { it.startsWith("download") })
        assertEquals(mapOf("version" to "0.9.0"), lastEvent(EventType.UPDATE_HANDED_OVER)?.data)
    }

    /** ADD 10, DEC Q66: an adapter that throws counts as a failed step; a thrown verification discards the download. */
    @Test
    fun aThrowingAdapterCountsAsAFailedStep() {
        offered("v0.9.0")

        val codes = listOf("download", "verify", "install").map { step ->
            adapters.throwingAt = step
            service.install(caller, InstallUpdate("0.9.0")).orFail()
            failedCode()
        }

        assertEquals(listOf("UPDATE_DOWNLOAD_FAILED", "UPDATE_VERIFICATION_FAILED", "UPDATE_INSTALL_FAILED"), codes)
        assertEquals(1, adapters.calls.count { it.startsWith("discard") })
        assertEquals("WARNING Update 0.9.0 failed: install crashed", log.entries.last())
    }

    /** Only the version of the current offer is installed: none yet, another version, or an offer that went away. */
    @Test
    fun onlyTheCurrentOfferCanBeInstalled() {
        val codes = mutableListOf<ErrorCode>()
        fun attempt(version: String) {
            codes += (service.install(caller, InstallUpdate(version)) as UseCaseResult.Failure).error.code
        }

        attempt("0.9.0")
        offered("v0.9.0")
        attempt("0.9.1")
        source.releases.clear()
        service.check(caller).orFail()
        attempt("0.9.0")

        assertEquals(List(3) { ErrorCode.NO_UPDATE }, codes)
        assertEquals(emptyList(), adapters.calls)
    }

    /** DEC Q10: a release that can only be linked to (Linux) is never downloaded or installed. */
    @Test
    fun aNotifyOnlyReleaseCannotBeInstalled() {
        source.releases += release("v0.9.0").copy(target = ReleaseTarget.NotifyOnly("https://example.org/releases/v0.9.0"))
        service.check(caller).orFail()

        val result = service.install(caller, InstallUpdate("0.9.0"))

        assertEquals(ErrorCode.UPDATE_NOT_INSTALLABLE, (result as UseCaseResult.Failure).error.code)
        assertEquals(emptyList(), adapters.calls)
    }

    /** ADD 10, DEC Q62: while uploads run, an install without an answer changes nothing, so the UI can ask. */
    @Test
    fun anInstallWhileUploadsRunNeedsAnAnswer() {
        offered("v0.9.0")
        runs.begin(RunState.AUTO_UPLOADER)

        val result = service.install(caller, InstallUpdate("0.9.0"))

        assertEquals(ErrorCode.UPLOADS_RUNNING, (result as UseCaseResult.Failure).error.code)
        assertEquals(emptyList(), adapters.calls)
        assertEquals(RunState.AUTO_UPLOADER to 0, runs.state to runs.stops)
    }

    /** DEC Q62 "Jetzt installieren": the update is downloaded and verified first, then the run stops, then it installs. */
    @Test
    fun installingNowStopsTheRunOnlyOnceTheUpdateIsVerified() {
        offered("v0.9.0")
        runs.begin()
        runs.onStop = { adapters.calls += "stop run" }

        service.install(caller, InstallUpdate("0.9.0", InstallTiming.NOW)).orFail()

        assertEquals(listOf("download", "verify", "stop", "install"), adapters.calls.map { it.substringBefore(" ") })
        assertEquals(mapOf("version" to "0.9.0"), lastEvent(EventType.UPDATE_HANDED_OVER)?.data)
    }

    /** ADD 10, DEC Q62: when the download or its verification fails, the uploads keep running. */
    @Test
    fun aFailedUpdateNeverStopsTheRun() {
        offered("v0.9.0")
        runs.begin()

        adapters.downloadFailing = "connection lost"
        service.install(caller, InstallUpdate("0.9.0", InstallTiming.NOW))
        adapters.downloadFailing = null
        adapters.verificationFailing = "checksum mismatch"
        service.install(caller, InstallUpdate("0.9.0", InstallTiming.NOW))

        assertEquals(RunState.QUEUE_ONLY to 0, runs.state to runs.stops)
    }

    /** DEC Q62 "Nach den Uploads installieren": verified now, announced as pending, handed over once the run has ended. */
    @Test
    fun anUpdateForAfterTheUploadsIsInstalledWhenTheRunEnds() {
        offered("v0.9.0")
        runs.begin()

        service.install(caller, InstallUpdate("0.9.0", InstallTiming.AFTER_UPLOADS)).orFail()
        val beforeTheEnd = adapters.calls.map { it.substringBefore(" ") }
        val pending = lastEvent(EventType.UPDATE_PENDING)?.data
        runs.end()

        assertEquals(listOf("download", "verify"), beforeTheEnd)
        assertEquals(mapOf("version" to "0.9.0"), pending)
        assertEquals("install /downloads/v0.9.0.msi", adapters.calls.last())
        assertEquals(mapOf("version" to "0.9.0"), lastEvent(EventType.UPDATE_HANDED_OVER)?.data)
        assertEquals(0, runs.stops)
    }

    /** DEC Q62, J1: uploads that started during the download are never interrupted without an answer. */
    @Test
    fun uploadsThatStartedDuringTheDownloadAreNotInterrupted() {
        offered("v0.9.0")
        adapters.deferred = true
        service.install(caller, InstallUpdate("0.9.0")).orFail()
        runs.begin()

        adapters.complete()

        assertEquals(mapOf("version" to "0.9.0"), lastEvent(EventType.UPDATE_PENDING)?.data)
        assertEquals(listOf("download", "verify"), adapters.calls.map { it.substringBefore(" ") })
        assertEquals(0, runs.stops)
    }

    /** DEC Q62: a cancelled install for after the uploads never happens; its download is removed. */
    @Test
    fun aCancelledPendingInstallNeverHappens() {
        offered("v0.9.0")
        runs.begin()
        service.install(caller, InstallUpdate("0.9.0", InstallTiming.AFTER_UPLOADS)).orFail()

        service.cancelPendingInstall(caller).orFail()
        runs.end()

        assertEquals(listOf("download", "verify", "discard"), adapters.calls.map { it.substringBefore(" ") })
        assertEquals(null, lastEvent(EventType.UPDATE_HANDED_OVER))
    }

    /** DEC Q62: "after the uploads" with no run left installs at once. */
    @Test
    fun anUpdateForAfterTheUploadsInstallsAtOnceWhenNoRunIsActive() {
        offered("v0.9.0")

        service.install(caller, InstallUpdate("0.9.0", InstallTiming.AFTER_UPLOADS)).orFail()

        assertEquals("install /downloads/v0.9.0.msi", adapters.calls.last())
        assertEquals(null, lastEvent(EventType.UPDATE_PENDING))
    }

    /** DEC Q66: a failed hand-over at the run's end has no caller to answer, so it is announced for the UI. */
    @Test
    fun aFailedHandOverAtTheRunsEndIsAnnounced() {
        offered("v0.9.0")
        runs.begin()
        service.install(caller, InstallUpdate("0.9.0", InstallTiming.AFTER_UPLOADS)).orFail()
        adapters.installFailing = "installer did not start"

        runs.end()

        assertEquals(mapOf("version" to "0.9.0", "code" to "UPDATE_INSTALL_FAILED"), lastEvent(EventType.UPDATE_FAILED)?.data)
        assertEquals(null, lastEvent(EventType.UPDATE_HANDED_OVER))
    }

    /** analysis/07 2.5, SC14: with the setting on (the default) the notes show at every start; the version is kept. AC7 test 2. */
    @Test
    fun theReleaseNotesShowAtEveryStartWhileTheSettingIsOn() {
        val starts = List(2) { service.releaseNotesAtStart(caller).orFail() }

        assertEquals(List(2) { installedNotes }, starts)
        assertEquals("0.8.0", settings.load().lastStartedVersion)
    }


    /** DEC Q65: with the setting off, the first start of a newer version shows the notes once. */
    @Test
    fun theReleaseNotesShowOnceAfterAnUpdate() {
        settings.save(UpdaterSettings(showReleaseNotes = false, lastStartedVersion = "0.7.0"))

        val starts = List(2) { service.releaseNotesAtStart(caller).orFail() }

        assertEquals(listOf(installedNotes, null), starts)
    }

    /** analysis/07 2.5: the notes can be opened at any time, whatever the setting; that is no start. AC7 test 1: with their page. */
    @Test
    fun theReleaseNotesCanBeOpenedAtAnyTime() {
        settings.save(UpdaterSettings(showReleaseNotes = false, lastStartedVersion = "0.7.0"))

        assertEquals(installedNotes, service.releaseNotes(caller).orFail())
        assertEquals("0.7.0", settings.load().lastStartedVersion)
    }

    /** SC14, DEC Q61: both options are stored; the version of the last start stays. */
    @Test
    fun theOptionsAreChangedAndKeepTheLastStartedVersion() {
        settings.save(UpdaterSettings(lastStartedVersion = "0.7.0"))
        val options = UpdaterOptions(showReleaseNotes = false, includePreReleases = true)

        val changed = service.changeOptions(caller, options).orFail()

        assertEquals(listOf(options, options), listOf(changed, service.options(caller).orFail()))
        assertEquals(UpdaterSettings(false, true, "0.7.0"), settings.load())
    }
}
