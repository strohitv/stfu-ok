package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.WatchPathId

/** Inbound port for the AutoUploader. Starting and stopping the run follow with C13. */
interface AutoUploaderPort {
    /**
     * "Alle Videos als hochgeladen markieren" (old W8, DEC Q24f, Q29h): every
     * video the scan finds in the directory and that is not queued goes to
     * the archive for the directory's account.
     */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun markAllAsUploaded(caller: CallerContext, command: MarkAllAsUploaded): UseCaseResult<List<ArchiveEntryView>>

    /** How each directory of the running routine is monitored (spec/07 Fallback, DEC Q31e); empty when none runs. */
    @RequiresPermission(Permission.READ)
    fun directoryModes(caller: CallerContext): UseCaseResult<Map<WatchPathId, DirectoryMode>>
}

data class MarkAllAsUploaded(val watchPathId: WatchPathId)
