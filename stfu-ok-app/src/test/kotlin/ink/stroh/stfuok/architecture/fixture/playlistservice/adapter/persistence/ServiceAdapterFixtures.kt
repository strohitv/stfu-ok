package ink.stroh.stfuok.architecture.fixture.playlistservice.adapter.persistence

import ink.stroh.stfuok.architecture.fixture.adapter.persistence.FixtureJdbcAdapter
import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import javax.sql.DataSource

/** Fixture: a playlist service adapter that uses a stfu-ok-core type. */
class ServiceAdapterUsingStfuCore(val entity: InternalEntity)

/** Fixture: a playlist service adapter that uses a stfu-ok adapter. */
class ServiceAdapterUsingStfuAdapter(val adapter: FixtureJdbcAdapter)

/** Fixture: a playlist service adapter with its own technology only. */
class CompliantServiceAdapter(val dataSource: DataSource)

/** Fixture: a playlist service adapter that uses Spring web outside the service app. */
class ServiceAdapterUsingWeb(val status: org.springframework.http.HttpStatus, val mapping: org.springframework.web.bind.annotation.RequestMapping?)

/** Fixture: a playlist service adapter that uses AWT. */
class ServiceAdapterUsingAwt(val point: java.awt.Point)
