package ink.stroh.stfuok.architecture.fixture.core.domain

import org.springframework.context.ApplicationContext
import java.nio.file.WatchService
import java.sql.Connection

/** Fixture: a core class that uses Spring. */
class CoreUsingSpring(val context: ApplicationContext)

/** Fixture: a core class that uses JDBC. */
class CoreUsingJdbc(val connection: Connection)

/** Fixture: a core class that uses the JDK directory watcher. */
class CoreUsingWatchService(val watcher: WatchService)

/** Fixture: a core class with plain types only. */
class CompliantCoreClass(val name: String, val sizes: List<Long>)
