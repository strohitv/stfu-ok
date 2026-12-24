package ink.stroh.stfuok.architecture.fixture.playlistservice.client

import ink.stroh.stfuok.architecture.fixture.playlistservice.adapter.persistence.CompliantServiceAdapter
import ink.stroh.stfuok.architecture.fixture.playlistservice.app.CompliantServiceController
import ink.stroh.stfuok.architecture.fixture.playlistservice.core.ServiceCoreTask

/** Fixture: the client uses a type of the service core. */
class ClientUsingServiceCore(val task: ServiceCoreTask)

/** Fixture: the client uses the service app. */
class ClientUsingServiceApp(val controller: CompliantServiceController)

/** Fixture: the client uses a service adapter. */
class ClientUsingServiceAdapter(val adapter: CompliantServiceAdapter)

/** Fixture: the client uses Spring. */
class ClientUsingSpring(val context: org.springframework.context.ApplicationContext)

/** Fixture: the client on the JDK's HTTP client only. */
class CompliantClient(val http: java.net.http.HttpClient)
