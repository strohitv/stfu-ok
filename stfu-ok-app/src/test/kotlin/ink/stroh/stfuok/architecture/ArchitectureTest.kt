package ink.stroh.stfuok.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import kotlin.test.Test

/** Applies the architecture rules to the production classes of all modules. */
class ArchitectureTest {

    private val root = "ink.stroh.stfuok"
    private val production = ClassFileImporter()
        .withImportOption(ImportOption.DoNotIncludeTests())
        .importPackages(root)

    @Test
    fun coreIsFreeOfFrameworks() = ArchitectureRules.coreIsFreeOfFrameworks(root).check(production)

    /** The playlist service core: no framework, and no dependency on stfu-ok-core (PS2 P1). */
    @Test
    fun playlistServiceCoreIsFreeOfFrameworks() =
        ArchitectureRules.coreIsFreeOfFrameworks("$root.playlistservice").check(production)

    @Test
    fun playlistServiceIsIndependentOfStfuOk() =
        ArchitectureRules.playlistServiceIndependentOfStfuOk(root).check(production)

    @Test
    fun playlistServiceClientStandsAlone() = ArchitectureRules.playlistServiceClientStandsAlone(root).check(production)

    @Test
    fun playlistServiceWindowStandsAlone() = ArchitectureRules.playlistServiceWindowStandsAlone(root).check(production)

    @Test
    fun playlistServiceClientOnlyInItsAdapters() = ArchitectureRules.playlistServiceClientOnlyInItsAdapters(root).check(production)

    @Test
    fun playlistServiceControlStandsAlone() = ArchitectureRules.playlistServiceControlStandsAlone(root).check(production)

    @Test
    fun sharedModulesStandAlone() = ArchitectureRules.sharedModulesStandAlone(root).check(production)

    @Test
    fun playlistServiceSetupStandsAlone() = ArchitectureRules.playlistServiceSetupStandsAlone(root).check(production)

    @Test
    fun webTypesOnlyInTheServiceApp() = ArchitectureRules.webTypesOnlyInTheServiceApp(root).check(production)

    @Test
    fun playlistServiceWithoutDesktopUi() = ArchitectureRules.playlistServiceWithoutDesktopUi(root).check(production)

    @Test
    fun controllersUseOnlyInboundPortsAndViewModels() =
        ArchitectureRules.controllersUseOnlyInboundPortsAndViewModels(root).check(production)

    @Test
    fun noUiTypesInPortsAndCore() = ArchitectureRules.noUiTypesInPortsAndCore(root).check(production)

    @Test
    fun noConsoleInPortsAndCore() = ArchitectureRules.noConsoleInPortsAndCore(root).check(production)

    @Test
    fun youTubeTypesOnlyInTheYouTubeAdapter() =
        ArchitectureRules.youTubeTypesOnlyInTheYouTubeAdapter(root).check(production)

    @Test
    fun noStaticHolderOfTheCurrentAccount() =
        ArchitectureRules.noStaticHolderOfTheCurrentAccount(root).check(production)

    @Test
    fun persistenceTechnologyOnlyInThePersistenceAdapter() =
        ArchitectureRules.persistenceTechnologyOnlyInThePersistenceAdapter(root).check(production)

    @Test
    fun scriptingOnlyInTheScriptAdapter() = ArchitectureRules.scriptingOnlyInTheScriptAdapter(root).check(production)

    @Test
    fun noSwing() = ArchitectureRules.noSwing(root).check(production)

    @Test
    fun keyringLibrariesOnlyInTheCredentialAdapter() =
        ArchitectureRules.keyringLibrariesOnlyInTheCredentialAdapter(root).check(production)

    @Test
    fun noSecretsInToString() = ArchitectureRules.noSecretsInToString(root).check(production)

    @Test
    fun inboundPortMethodsRequireAPermission() =
        ArchitectureRules.inboundPortMethodsRequireAPermission(root).check(production)
}
