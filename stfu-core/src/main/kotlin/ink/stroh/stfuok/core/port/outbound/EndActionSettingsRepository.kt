package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.EndActionSettings

/** Outbound port: the end action settings of this installation (not account-scoped, DEC I2). */
interface EndActionSettingsRepository {
    /** The defaults until something is saved. */
    fun load(): EndActionSettings

    fun save(settings: EndActionSettings)
}
