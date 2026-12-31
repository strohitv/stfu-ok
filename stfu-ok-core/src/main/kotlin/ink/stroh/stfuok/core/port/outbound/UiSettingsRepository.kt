package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.UiSettings

/** Outbound port: the user interface settings of this installation (not account-scoped, DEC Q242). */
interface UiSettingsRepository {
    /** No language until one is saved. */
    fun load(): UiSettings

    fun save(settings: UiSettings)
}
