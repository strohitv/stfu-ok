package ink.stroh.stfuok.core.port.inbound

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
}

data class MarkAllAsUploaded(val watchPathId: WatchPathId)
