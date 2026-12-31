package ink.stroh.stfuok.architecture.fixture.adapter.persistence

import ink.stroh.stfuok.architecture.fixture.core.port.outbound.FixtureRepository

/** Fixture: an outbound adapter. */
class FixtureRepositoryAdapter : FixtureRepository {
    override fun count() = 0
}
