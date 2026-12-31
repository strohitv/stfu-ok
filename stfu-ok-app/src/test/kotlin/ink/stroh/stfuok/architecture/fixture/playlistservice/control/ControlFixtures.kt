package ink.stroh.stfuok.architecture.fixture.playlistservice.control

import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import ink.stroh.stfuok.architecture.fixture.instance.CompliantInstance
import ink.stroh.stfuok.architecture.fixture.playlistservice.client.CompliantClient
import ink.stroh.stfuok.architecture.fixture.playlistservice.core.ServiceCoreTask
import ink.stroh.stfuok.architecture.fixture.playlistservice.window.CompliantWindow

/** Fixture: the control program shows the window, uses the client and the shared desktop parts. */
class CompliantControl(val window: CompliantWindow, val client: CompliantClient, val instance: CompliantInstance)

/** Fixture: the control program uses stfu-ok-core. */
class ControlUsingStfuCore(val entity: InternalEntity)

/** Fixture: the control program uses the service core instead of the client. */
class ControlUsingServiceCore(val task: ServiceCoreTask)
