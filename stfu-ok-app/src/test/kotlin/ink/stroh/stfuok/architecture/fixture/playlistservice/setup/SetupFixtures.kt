package ink.stroh.stfuok.architecture.fixture.playlistservice.setup

import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import ink.stroh.stfuok.architecture.fixture.playlistservice.client.CompliantClient
import ink.stroh.stfuok.architecture.fixture.playlistservice.core.ServiceCoreTask

/** Fixture: the setup uses the client and the JDK. */
class CompliantSetup(val client: CompliantClient, val folder: java.nio.file.Path)

/** Fixture: the setup uses stfu-ok-core. */
class SetupUsingStfuCore(val entity: InternalEntity)

/** Fixture: the setup uses the service core. */
class SetupUsingServiceCore(val task: ServiceCoreTask)
