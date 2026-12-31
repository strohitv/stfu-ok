package ink.stroh.stfuok.architecture.fixture.playlistservice.window

import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import ink.stroh.stfuok.architecture.fixture.playlistservice.client.CompliantClient
import ink.stroh.stfuok.architecture.fixture.playlistservice.core.ServiceCoreTask

/** Fixture: the window shows JavaFX controls and uses the client. */
class CompliantWindow(val label: javafx.scene.control.Label, val client: CompliantClient)

/** Fixture: the window uses Spring. */
class WindowUsingSpring(val context: org.springframework.context.ApplicationContext)

/** Fixture: the window uses stfu-ok-core. */
class WindowUsingStfuCore(val entity: InternalEntity)

/** Fixture: the window uses the service core instead of the client. */
class WindowUsingServiceCore(val task: ServiceCoreTask)
