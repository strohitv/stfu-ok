package ink.stroh.stfuok.architecture.fixture.core.port.inbound

import ink.stroh.stfuok.architecture.fixture.core.domain.ExposedId

/** Fixture: an inbound port with its transfer type. */
interface FixturePort {
    fun find(id: ExposedId): FixtureView
}

data class FixtureView(val id: ExposedId, val title: String)
