package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.PlaylistServiceSettings

/** Outbound port: the playlist service connection of this installation (DEC Q52, Q77); its password is never here. */
interface PlaylistServiceSettingsRepository {
    /** The defaults until something is saved. */
    fun load(): PlaylistServiceSettings

    fun save(settings: PlaylistServiceSettings)
}
