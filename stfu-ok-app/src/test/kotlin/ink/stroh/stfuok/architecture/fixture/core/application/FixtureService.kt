package ink.stroh.stfuok.architecture.fixture.core.application

import ink.stroh.stfuok.architecture.fixture.core.domain.ExposedId
import ink.stroh.stfuok.architecture.fixture.core.port.inbound.FixturePort
import ink.stroh.stfuok.architecture.fixture.core.port.inbound.FixtureView
import ink.stroh.stfuok.architecture.fixture.core.port.outbound.FixtureRepository

/** Fixture: a use case implementing the inbound port. */
class FixtureService(private val repository: FixtureRepository) : FixturePort {
    override fun find(id: ExposedId) = FixtureView(id, "count " + repository.count())
}
