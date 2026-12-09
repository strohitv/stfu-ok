package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.UpdaterSettings

/** Outbound port: the Updater's settings of this installation (not account-scoped). */
interface UpdaterSettingsRepository {
    /** The defaults until something is saved. */
    fun load(): UpdaterSettings

    fun save(settings: UpdaterSettings)
}
