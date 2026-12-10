package ink.stroh.stfuok.architecture.fixture.ui

import ink.stroh.stfuok.architecture.fixture.adapter.persistence.FixtureRepositoryAdapter
import ink.stroh.stfuok.architecture.fixture.core.application.FixtureService
import ink.stroh.stfuok.architecture.fixture.core.domain.ExposedId
import ink.stroh.stfuok.architecture.fixture.core.domain.InternalEntity
import ink.stroh.stfuok.architecture.fixture.core.port.inbound.FixturePort
import ink.stroh.stfuok.architecture.fixture.core.port.outbound.FixtureRepository
import java.sql.Connection

/** Fixture: a UI view model. */
class FixtureViewModel {
    var title: String = ""
}

/** Fixture: a controller that uses only an inbound port, its types and a view model. */
class CompliantController(private val port: FixturePort, private val viewModel: FixtureViewModel) {
    fun show(raw: String) {
        viewModel.title = port.find(ExposedId(raw)).title
    }
}

/** Fixture: a controller that calls the use case implementation directly. */
class ServiceCallingController(val service: FixtureService)

/** Fixture: a controller that uses an outbound port. */
class OutboundPortController(val repository: FixtureRepository)

/** Fixture: a controller that uses an outbound adapter. */
class OutboundAdapterController(val adapter: FixtureRepositoryAdapter)

/** Fixture: a controller that uses a domain class no inbound port exposes. */
class DomainInternalsController(val entity: InternalEntity)

/** Fixture: a controller that uses persistence classes. */
class JdbcController(val connection: Connection)

/** Fixture: a controller that compiles scripts itself. */
class ScriptingController(val configuration: kotlin.script.experimental.api.ScriptCompilationConfiguration)

/** Fixture: a controller that uses the Kotlin compiler directly. */
class CompilerController(val collector: org.jetbrains.kotlin.cli.common.messages.MessageCollector)

/** Fixture: talks to the OS keyring itself instead of going through the credential store port. */
class KeyringController(val keyring: com.github.javakeyring.Keyring)

/** Fixture: uses the macOS keychain binding directly. */
class KeychainController(val keychain: pt.davidafsilva.apple.OSXKeychain)
