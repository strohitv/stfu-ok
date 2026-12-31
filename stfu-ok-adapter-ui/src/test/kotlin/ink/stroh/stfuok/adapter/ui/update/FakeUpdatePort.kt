package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.InstallUpdate
import ink.stroh.stfuok.core.port.inbound.UpdateInstallation
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UpdaterOptions
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** The Updater in memory: [offer] is what check gives; records every call. */
class FakeUpdatePort(private val inCore: () -> Boolean = { true }) : UpdatePort {
    val calls = mutableListOf<String>()
    var offer: UpdateOffer? = null
    var checkRefusal: UseCaseError? = null
    var notesAtStart: ReleaseNotes? = null
    var notes: ReleaseNotes? = null
    var options = UpdaterOptions(showReleaseNotes = false, includePreReleases = false)

    private fun called(call: String) {
        check(inCore()) { "$call outside the core executor" }
        calls += call
    }

    override fun check(caller: CallerContext): UseCaseResult<UpdateOffer?> {
        called("check")
        return checkRefusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(offer)
    }

    override fun install(caller: CallerContext, command: InstallUpdate): UseCaseResult<UpdateInstallation> {
        called("install ${command.version} ${command.timing}")
        return UseCaseResult.Success(UpdateInstallation.DOWNLOADING)
    }

    override fun releaseNotesAtStart(caller: CallerContext): UseCaseResult<ReleaseNotes?> {
        called("releaseNotesAtStart")
        return UseCaseResult.Success(notesAtStart)
    }

    override fun releaseNotes(caller: CallerContext): UseCaseResult<ReleaseNotes?> {
        called("releaseNotes")
        return UseCaseResult.Success(notes)
    }

    override fun options(caller: CallerContext): UseCaseResult<UpdaterOptions> {
        called("options")
        return UseCaseResult.Success(options)
    }

    override fun changeOptions(caller: CallerContext, options: UpdaterOptions): UseCaseResult<UpdaterOptions> {
        called("changeOptions ${options.showReleaseNotes} ${options.includePreReleases}")
        this.options = options
        return UseCaseResult.Success(options)
    }

    override fun cancelPendingInstall(caller: CallerContext): UseCaseResult<Unit> {
        called("cancelPendingInstall")
        return UseCaseResult.Success(Unit)
    }
}
