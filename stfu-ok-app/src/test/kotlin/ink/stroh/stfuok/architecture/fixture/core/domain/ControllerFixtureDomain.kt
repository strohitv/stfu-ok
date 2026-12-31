package ink.stroh.stfuok.architecture.fixture.core.domain

/** Fixture: a domain identifier that an inbound port exposes. */
@JvmInline
value class ExposedId(val value: String)

/** Fixture: a domain class that no inbound port exposes. */
class InternalEntity(val id: ExposedId, val secretState: Int)
