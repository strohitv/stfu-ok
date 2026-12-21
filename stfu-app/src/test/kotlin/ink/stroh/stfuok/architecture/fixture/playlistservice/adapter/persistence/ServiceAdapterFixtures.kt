package ink.stroh.stfuok.architecture.fixture.playlistservice.adapter.persistence

import ink.stroh.stfuok.architecture.fixture.adapter.persistence.FixtureJdbcAdapter
import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import javax.sql.DataSource

/** Fixture: a playlist service adapter that uses a stfu-core type. */
class ServiceAdapterUsingStfuCore(val entity: InternalEntity)

/** Fixture: a playlist service adapter that uses a stfu-ok adapter. */
class ServiceAdapterUsingStfuAdapter(val adapter: FixtureJdbcAdapter)

/** Fixture: a playlist service adapter with its own technology only. */
class CompliantServiceAdapter(val dataSource: DataSource)
