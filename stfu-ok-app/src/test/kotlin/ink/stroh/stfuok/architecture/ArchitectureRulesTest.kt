package ink.stroh.stfuok.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.ArchRule
import kotlin.test.Test
import kotlin.test.assertTrue

/** Proves that each architecture rule reports the violating fixtures and only those. */
class ArchitectureRulesTest {

    private val root = "ink.stroh.stfuok.architecture.fixture"
    private val fixtures = ClassFileImporter().importPackages(root)

    private fun reported(rule: ArchRule): String =
        rule.evaluate(fixtures).failureReport.details.joinToString("\n")

    private fun assertReported(rule: ArchRule, vararg classNames: String) {
        val report = reported(rule)
        classNames.forEach { assertTrue("$root.$it" in report, "$it not reported in:\n$report") }
    }

    private fun assertNotReported(rule: ArchRule, vararg classNames: String) {
        val report = reported(rule)
        classNames.forEach { assertTrue("$root.$it" !in report, "$it wrongly reported in:\n$report") }
    }

    @Test
    fun coreRuleReportsFrameworkTypesInTheCore() {
        val rule = ArchitectureRules.coreIsFreeOfFrameworks(root)
        assertReported(rule, "core.domain.CoreUsingSpring", "core.domain.CoreUsingJdbc", "core.domain.CoreUsingWatchService")
        assertNotReported(rule, "core.domain.CompliantCoreClass")
    }

    @Test
    fun controllerRuleReportsControllersThatBypassTheInboundPorts() {
        val rule = ArchitectureRules.controllersUseOnlyInboundPortsAndViewModels(root)
        assertReported(
            rule,
            "ui.ServiceCallingController",
            "ui.OutboundPortController",
            "ui.OutboundAdapterController",
            "ui.DomainInternalsController",
            "ui.JdbcController",
        )
        assertNotReported(rule, "ui.CompliantController")
    }

    @Test
    fun uiTypeRuleReportsSwingAndAwtTypesInPorts() {
        val rule = ArchitectureRules.noUiTypesInPortsAndCore(root)
        assertReported(rule, "core.port.inbound.SwingPort", "core.port.inbound.AwtView")
        assertNotReported(rule, "core.port.inbound.FixturePort", "core.port.inbound.FixtureView")
    }

    @Test
    fun consoleRuleReportsStandardStreamsAndConsoleTypesInTheCore() {
        val rule = ArchitectureRules.noConsoleInPortsAndCore(root)
        assertReported(
            rule,
            "core.application.PrintingUseCase",
            "core.application.ErrorWritingUseCase",
            "core.application.ReadingUseCase",
            "core.application.ConsoleUsingUseCase",
        )
        assertNotReported(rule, "core.application.FixtureService")
    }

    @Test
    fun persistenceRuleReportsDatabaseTechnologyOutsideThePersistenceAdapter() {
        val rule = ArchitectureRules.persistenceTechnologyOnlyInThePersistenceAdapter(root)
        assertReported(rule, "ui.JdbcController", "core.domain.CoreUsingJdbc")
        assertNotReported(rule, "adapter.persistence.FixtureJdbcAdapter")
    }

    /** PS3 P1: the playlist service is its own program; it uses neither stfu-ok-core nor stfu-ok's adapters. */
    @Test
    fun playlistServiceRuleReportsUsesOfStfuOk() {
        val rule = ArchitectureRules.playlistServiceIndependentOfStfuOk(root)
        assertReported(
            rule,
            "playlistservice.adapter.persistence.ServiceAdapterUsingStfuCore",
            "playlistservice.adapter.persistence.ServiceAdapterUsingStfuAdapter",
        )
        assertNotReported(rule, "playlistservice.adapter.persistence.CompliantServiceAdapter")
    }

    /** PS6 P1: the client module uses neither the service (core, app, adapters) nor Spring. */
    @Test
    fun clientRuleReportsUsesOfTheServiceAndOfSpring() {
        val rule = ArchitectureRules.playlistServiceClientStandsAlone(root)
        assertReported(
            rule,
            "playlistservice.client.ClientUsingServiceCore",
            "playlistservice.client.ClientUsingServiceApp",
            "playlistservice.client.ClientUsingServiceAdapter",
            "playlistservice.client.ClientUsingSpring",
        )
        assertNotReported(rule, "playlistservice.client.CompliantClient")
    }

    /** PS7a P1: the window shows JavaFX, uses the client only, nothing of stfu-ok and no Spring. */
    @Test
    fun windowRuleReportsUsesOfStfuOkSpringAndTheService() {
        val rule = ArchitectureRules.playlistServiceWindowStandsAlone(root)
        assertReported(
            rule,
            "playlistservice.window.WindowUsingSpring",
            "playlistservice.window.WindowUsingStfuCore",
            "playlistservice.window.WindowUsingServiceCore",
        )
        assertNotReported(rule, "playlistservice.window.CompliantWindow")
        assertNotReported(ArchitectureRules.playlistServiceWithoutDesktopUi(root), "playlistservice.window.CompliantWindow")
    }

    /** PS7b P11: inside stfu-ok only the playlist service adapter and the UI's window host use the client and the window. */
    @Test
    fun playlistServiceClientRuleReportsOtherStfuOkPlaces() {
        val rule = ArchitectureRules.playlistServiceClientOnlyInItsAdapters(root)
        assertReported(rule, "adapter.youtube.AdapterUsingThePlaylistServiceClient", "ui.ViewUsingThePlaylistServiceWindow")
        assertNotReported(rule, "adapter.playlistservice.ConnectorUsingTheClient", "adapter.ui.playlistservice.WindowHost")
    }

    /** PS9 item 22: the setup uses the client and the JDK only; inside stfu-ok only the window host uses it. */
    @Test
    fun setupRulesReportStfuOkAndServiceInternalsAndOtherStfuOkPlaces() {
        val rule = ArchitectureRules.playlistServiceSetupStandsAlone(root)
        assertReported(rule, "playlistservice.setup.SetupUsingStfuCore", "playlistservice.setup.SetupUsingServiceCore")
        assertNotReported(rule, "playlistservice.setup.CompliantSetup")
        assertReported(ArchitectureRules.playlistServiceClientOnlyInItsAdapters(root), "ui.ViewUsingThePlaylistServiceSetup")
    }

    /** PS7c item 37: the control program uses the window, the client and the shared parts, nothing of stfu-ok or the service. */
    @Test
    fun controlRuleReportsUsesOfStfuOkAndTheServiceInternals() {
        val rule = ArchitectureRules.playlistServiceControlStandsAlone(root)
        assertReported(rule, "playlistservice.control.ControlUsingStfuCore", "playlistservice.control.ControlUsingServiceCore")
        assertNotReported(rule, "playlistservice.control.CompliantControl")
    }

    /** PS7c item 37: the shared desktop modules know neither stfu-ok nor the playlist service. */
    @Test
    fun sharedModulesRuleReportsUsesOfEitherProgram() {
        val rule = ArchitectureRules.sharedModulesStandAlone(root)
        assertReported(rule, "instance.InstanceUsingStfuCore", "instance.InstanceUsingThePlaylistService")
        assertNotReported(rule, "instance.CompliantInstance")
    }

    /** PS5 P1: Spring web, the servlet API and Tomcat only in the service app. */
    @Test
    fun webRuleReportsWebTypesOutsideTheServiceApp() {
        val rule = ArchitectureRules.webTypesOnlyInTheServiceApp(root)
        assertReported(rule, "playlistservice.adapter.persistence.ServiceAdapterUsingWeb")
        assertNotReported(rule, "playlistservice.app.CompliantServiceController", "playlistservice.adapter.persistence.CompliantServiceAdapter")
    }

    /** PS5 P1, DEC Q302: the playlist service never shows a window. */
    @Test
    fun desktopUiRuleReportsWindowTypesInThePlaylistService() {
        val rule = ArchitectureRules.playlistServiceWithoutDesktopUi(root)
        assertReported(rule, "playlistservice.app.ServiceAppUsingJavaFx", "playlistservice.adapter.persistence.ServiceAdapterUsingAwt")
        assertNotReported(rule, "playlistservice.app.CompliantServiceController", "ui.CompliantController")
    }

    /** AC2c P7, DEC Q353 b: every window is a JavaFX Stage, so screen readers reach it. */
    @Test
    fun swingRuleReportsAWindowBuiltWithSwing() {
        val rule = ArchitectureRules.noSwing(root)
        assertReported(rule, "ui.SwingMainWindow")
        assertNotReported(rule, "ui.StageMainWindow")
    }

    @Test
    fun scriptingRuleReportsTheKotlinCompilerOutsideTheScriptAdapter() {
        val rule = ArchitectureRules.scriptingOnlyInTheScriptAdapter(root)
        assertReported(rule, "ui.ScriptingController", "ui.CompilerController")
        assertNotReported(rule, "adapter.script.FixtureScriptAdapter")
    }

    @Test
    fun credentialRuleReportsKeyringLibrariesOutsideTheCredentialAdapter() {
        val rule = ArchitectureRules.keyringLibrariesOnlyInTheCredentialAdapter(root)
        assertReported(rule, "ui.KeyringController", "ui.KeychainController")
        assertNotReported(rule, "adapter.credentials.FixtureCredentialAdapter")
    }

    @Test
    fun youTubeRuleReportsLibraryTypesOutsideTheYouTubeAdapter() {
        val rule = ArchitectureRules.youTubeTypesOnlyInTheYouTubeAdapter(root, listOf("ink.stroh.stfuok.architecture.fakelib.youtube.."))
        assertReported(rule, "ui.VideoPreview", "core.port.outbound.VideoUploadPort")
        assertNotReported(rule, "adapter.youtube.YouTubeUploadAdapter")
    }

    @Test
    fun youTubeRuleCoversGooglesClientOAuthAndAuthLibraries() {
        val rule = ArchitectureRules.youTubeTypesOnlyInTheYouTubeAdapter(root)
        assertReported(rule, "ui.GoogleSignInView", "ui.GoogleCredentialsView")
        assertNotReported(rule, "adapter.youtube.FixtureOAuthAdapter")
    }

    @Test
    fun accountHolderRuleReportsStaticFieldsThatHoldAnAccount() {
        val rule = ArchitectureRules.noStaticHolderOfTheCurrentAccount(root)
        assertReported(
            rule,
            "session.CurrentAccount.value",
            "session.ActiveSession.user",
            "session.SessionStateKt.currentAccountId",
        )
        assertNotReported(
            rule,
            "session.CompliantAccountsKt.ACCOUNT_KEY",
            "session.FixtureAccount.NONE",
            "session.AccountRules.INSTANCE",
            "session.AccountSelection.selected",
        )
    }

    @Test
    fun secretRuleReportsToStringMethodsThatPrintSecrets() {
        val rule = ArchitectureRules.noSecretsInToString(root)
        assertReported(rule, "auth.SignInResult.toString", "auth.ClientConfig.toString", "auth.AccessToken.toString", "auth.ServiceLogin.toString")
        assertNotReported(rule, "auth.SignInRequest.toString", "auth.UploadInfo.toString")
    }

    @Test
    fun permissionRuleReportsInboundPortMethodsWithoutTagOrCallerContext() {
        val rule = ArchitectureRules.inboundPortMethodsRequireAPermission(root)
        assertReported(rule, "core.port.inbound.FixturePort.find", "core.port.inbound.CallerlessFixturePort.find")
        assertNotReported(rule, "core.port.inbound.TaggedFixturePort.find")
    }
}
