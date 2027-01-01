package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.LegacyCSharpSettings

/** Outbound port: the Legacy C# Support settings of this installation (CS3 P4; not account-scoped). */
interface LegacyCSharpSettingsRepository {
    /** The defaults until something is saved. */
    fun load(): LegacyCSharpSettings

    fun save(settings: LegacyCSharpSettings)
}
