package ink.stroh.stfuok.architecture.fixture.instance

import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import ink.stroh.stfuok.architecture.fixture.playlistservice.client.CompliantClient

/** Fixture: a shared desktop part on the JDK only. */
class CompliantInstance(val folder: java.nio.file.Path)

/** Fixture: a shared part that uses stfu-ok-core. */
class InstanceUsingStfuCore(val entity: InternalEntity)

/** Fixture: a shared part that uses the playlist service. */
class InstanceUsingThePlaylistService(val client: CompliantClient)
