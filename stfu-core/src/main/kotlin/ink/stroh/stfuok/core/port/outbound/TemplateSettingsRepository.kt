package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.TemplateSettings

/** Outbound port: the template settings of this installation (DEC P3; not account-scoped). */
interface TemplateSettingsRepository {
    /** The defaults until something is saved. */
    fun load(): TemplateSettings

    fun save(settings: TemplateSettings)
}
