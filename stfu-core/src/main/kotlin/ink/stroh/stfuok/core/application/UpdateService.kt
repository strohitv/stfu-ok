package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.Version
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.InstallTiming
import ink.stroh.stfuok.core.port.inbound.InstallUpdate
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UpdateInstallation
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UpdaterOptions
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.DownloadResult
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes
import ink.stroh.stfuok.core.port.outbound.Release
import ink.stroh.stfuok.core.port.outbound.ReleaseListing
import ink.stroh.stfuok.core.port.outbound.ReleaseSource
import ink.stroh.stfuok.core.port.outbound.ReleaseTarget
import ink.stroh.stfuok.core.port.outbound.UpdateDownloader
import ink.stroh.stfuok.core.port.outbound.UpdateInstaller
import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import ink.stroh.stfuok.core.port.outbound.UpdateVerifier
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository

/** The Updater's decisions (ADD 10, DEC Q61-Q66, SC14): compare, offer, verify before installing, release notes. */
class UpdateService(
    installedVersion: String,
    private val source: ReleaseSource,
    private val settings: UpdaterSettingsRepository,
    private val downloader: UpdateDownloader,
    private val verifier: UpdateVerifier,
    private val installer: UpdateInstaller,
    private val events: EventBus,
    private val runs: RunControlPort,
    private val notes: InstalledReleaseNotes,
    private val log: System.Logger = System.getLogger(UpdateService::class.java.name),
) : UpdatePort {
    private val installed = requireNotNull(Version.parse(installedVersion)) { "not a version: $installedVersion" }

    private fun uploadsRun(): Boolean =
        (runs.status(CallerContext.LOCAL_DESKTOP) as? UseCaseResult.Success)?.value?.state.let { it != null && it != RunState.STOPPED }

    /** An adapter that throws counts as a failed step (DEC Q66): nothing of the Updater reaches the uploads. */
    private inline fun <T> guarded(failed: (String) -> T, call: () -> T): T = try {
        call()
    } catch (e: RuntimeException) {
        failed(e.message ?: e.javaClass.simpleName)
    }

    /** DEC Q66, J1: logged and announced; nothing retries by itself, the offer stays for "try again". */
    private fun updateFailed(version: Version, reason: String?, code: ErrorCode) {
        downloading = false
        log.log(System.Logger.Level.WARNING, "Update {0} failed: {1}", version, reason)
        events.publish(EventType.UPDATE_FAILED, "update", null, mapOf("version" to version.toString(), "code" to code.name))
    }

    private fun checkFailed(reason: String?): UseCaseResult<UpdateOffer?> {
        log.log(System.Logger.Level.WARNING, "Update check failed: {0}", reason)
        return UseCaseResult.Success(null)
    }

    private fun versionOf(release: Release): Version? = Version.parse(release.tag).also {
        if (it == null) log.log(System.Logger.Level.INFO, "Release tag {0} is no version, skipped", release.tag)
    }

    /** DEC J2: the notes of the offered release only; ones that cannot be fetched are left out and logged. */
    private fun notesOf(release: Release): Map<String, ReleaseNotes> = release.notes.mapNotNull { (language, location) ->
        val text = try {
            source.notes(location.download)
        } catch (e: RuntimeException) {
            null
        }
        if (text == null) log.log(System.Logger.Level.WARNING, "Release notes {0} could not be fetched", location.download)
        text?.let { language to ReleaseNotes(it, location.page) }
    }.toMap()

    /** The release of the last offer, so that only what the user saw is installed. */
    private var offered: Pair<Version, Release>? = null

    /** True from the start of a download until its update is handed over, pending or failed (DEC J1). */
    private var downloading = false

    override fun install(caller: CallerContext, command: InstallUpdate): UseCaseResult<UpdateInstallation> {
        val (version, release) = offered?.takeIf { (version, _) -> version.toString() == command.version }
            ?: return failure(ErrorCode.NO_UPDATE, command.version)
        val target = release.target as? ReleaseTarget.Installable ?: return failure(ErrorCode.UPDATE_NOT_INSTALLABLE, command.version)
        if (command.timing == null && uploadsRun()) return failure(ErrorCode.UPLOADS_RUNNING, command.version)
        if (downloading) return UseCaseResult.Success(UpdateInstallation.DOWNLOADING)
        downloading = true
        try {
            downloader.download(target.download) { downloaded(version, target, command.timing, it) }
        } catch (e: RuntimeException) {
            updateFailed(version, e.message ?: e.javaClass.simpleName, ErrorCode.UPDATE_DOWNLOAD_FAILED)
        }
        return UseCaseResult.Success(UpdateInstallation.DOWNLOADING)
    }

    private fun downloaded(version: Version, target: ReleaseTarget.Installable, timing: InstallTiming?, result: DownloadResult) {
        val file = when (result) {
            is DownloadResult.Downloaded -> result.file
            is DownloadResult.Failed -> return updateFailed(version, result.reason, ErrorCode.UPDATE_DOWNLOAD_FAILED)
        }
        try {
            verifier.verify(file, target.checksum, target.signature) { verified(version, file, timing, it) }
        } catch (e: RuntimeException) {
            verified(version, file, timing, UpdateStepResult.Failed(e.message ?: e.javaClass.simpleName))
        }
    }

    /**
     * DEC Q62, J1: a verified update stops the run only when the user chose "now"; otherwise uploads that run (also
     * ones that started during the download) are never interrupted and the update waits for the run's end.
     */
    private fun verified(version: Version, file: String, timing: InstallTiming?, result: UpdateStepResult) {
        if (result is UpdateStepResult.Failed) {
            downloader.discard(file)
            return updateFailed(version, result.reason, ErrorCode.UPDATE_VERIFICATION_FAILED)
        }
        if (uploadsRun()) {
            if (timing != InstallTiming.NOW) {
                downloading = false
                pending = version to file
                events.publish(EventType.UPDATE_PENDING, "update", null, mapOf("version" to version.toString()))
                return
            }
            runs.stop(CallerContext.LOCAL_DESKTOP)
        }
        handOver(version, file)
    }

    override fun releaseNotesAtStart(caller: CallerContext): UseCaseResult<ReleaseNotes?> {
        val stored = settings.load()
        settings.save(stored.copy(lastStartedVersion = installed.toString()))
        val updated = stored.lastStartedVersion?.let(Version::parse)?.let { it < installed } == true
        return UseCaseResult.Success(notes.releaseNotes().takeIf { stored.showReleaseNotes || updated })
    }

    override fun releaseNotes(caller: CallerContext): UseCaseResult<ReleaseNotes?> = UseCaseResult.Success(notes.releaseNotes())

    override fun options(caller: CallerContext): UseCaseResult<UpdaterOptions> =
        UseCaseResult.Success(settings.load().let { UpdaterOptions(it.showReleaseNotes, it.includePreReleases) })

    override fun changeOptions(caller: CallerContext, options: UpdaterOptions): UseCaseResult<UpdaterOptions> {
        settings.save(settings.load().copy(showReleaseNotes = options.showReleaseNotes, includePreReleases = options.includePreReleases))
        return options(caller)
    }

    override fun cancelPendingInstall(caller: CallerContext): UseCaseResult<Unit> {
        pending?.let { (_, file) -> downloader.discard(file) }
        pending = null
        return UseCaseResult.Success(Unit)
    }

    private fun handOver(version: Version, file: String) {
        val installation = guarded(UpdateStepResult::Failed) { installer.install(file) }
        if (installation is UpdateStepResult.Failed) return updateFailed(version, installation.reason, ErrorCode.UPDATE_INSTALL_FAILED)
        downloading = false
        events.publish(EventType.UPDATE_HANDED_OVER, "update", null, mapOf("version" to version.toString()))
    }

    /** A verified update waiting for the run to end (DEC Q62), like an end action. */
    private var pending: Pair<Version, String>? = null

    init {
        events.subscribe(CallerContext.LOCAL_DESKTOP) { onEvent(it) }
    }

    private fun onEvent(event: Event) {
        if (event.type != EventType.RUN_STATE_CHANGED || event.data["state"] != RunState.STOPPED.name) return
        val (version, file) = pending ?: return
        pending = null
        handOver(version, file)
    }

    override fun check(caller: CallerContext): UseCaseResult<UpdateOffer?> {
        val result = try {
            source.releases()
        } catch (e: RuntimeException) {
            return checkFailed(e.message)
        }
        val listing = when (result) {
            is ReleaseListing.Listed -> result
            is ReleaseListing.Failed -> return checkFailed(result.reason)
        }
        val preReleases = settings.load().includePreReleases
        val newest = listing.releases
            .filterNot { it.draft }
            .mapNotNull { release -> versionOf(release)?.let { it to release } }
            .filter { (version, release) -> preReleases || !(release.preRelease || version.isPreRelease) }
            .filter { (version, _) -> version > installed }
            .maxByOrNull { (version, _) -> version }
        offered = newest
        if (newest == null) return UseCaseResult.Success(null)
        val (version, release) = newest
        log.log(System.Logger.Level.INFO, "Update {0} available", version)
        return UseCaseResult.Success(UpdateOffer(
                version.toString(), notesOf(release), release.target is ReleaseTarget.Installable,
                (release.target as? ReleaseTarget.NotifyOnly)?.link,
            ))
    }
}
