package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AutoUploaderSettings

/** Outbound port: the AutoUploader settings of this installation (DEC Q30, Q77; not account-scoped). */
interface AutoUploaderSettingsRepository {
    /** The defaults until something is saved. */
    fun load(): AutoUploaderSettings

    fun save(settings: AutoUploaderSettings)
}
