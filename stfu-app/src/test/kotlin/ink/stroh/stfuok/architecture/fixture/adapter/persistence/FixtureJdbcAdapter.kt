package ink.stroh.stfuok.architecture.fixture.adapter.persistence

import javax.sql.DataSource

/** Fixture: database technology inside the persistence adapter, where it belongs. */
class FixtureJdbcAdapter(val dataSource: DataSource)
