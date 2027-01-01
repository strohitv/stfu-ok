package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Appearance
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.SettingsService
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.inbound.EditSettings
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.ResultCategory
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q149-Q151, P1-P2: reading and saving the settings of the settings dialog. */
class SettingsServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val autoUploader = InMemoryAutoUploaderSettingsRepository()
    private val templates = InMemoryTemplateSettingsRepository()
    private val endActions = InMemoryEndActionSettingsRepository()
    private val ui = InMemoryUiSettingsRepository()
    private val service = SettingsService(autoUploader, templates, endActions, ui)

    @Test
    fun theDefaultsAreReadWhenNothingIsStored() {
        val expected = SettingsView(
            pollingInterval = Duration.ofSeconds(10),
            safetyRescanInterval = Duration.ofMinutes(10),
            stabilityPeriod = Duration.ofSeconds(5),
            ignoredFiles = "*.part;*.tmp;*.crdownload",
            madeForKidsDefault = false,
        )

        assertEquals(UseCaseResult.Success(expected), service.settings(caller))
    }

    @Test
    fun theStoredValuesAreRead() {
        autoUploader.save(
            AutoUploaderSettings(
                stabilityPeriod = Duration.ofSeconds(7),
                ignoredFiles = "*.part",
                pollingInterval = Duration.ofSeconds(30),
                safetyRescanInterval = null,
            ),
        )
        templates.save(TemplateSettings(madeForKidsDefault = true))

        val expected = SettingsView(Duration.ofSeconds(30), null, Duration.ofSeconds(7), "*.part", madeForKidsDefault = true)
        assertEquals(UseCaseResult.Success(expected), service.settings(caller))
    }

    /** DEC V1: the command line and script of the end actions are read with the other settings. */
    @Test
    fun theEndActionSettingsAreRead() {
        val stored = EndActionSettings("backup.sh --all", closeAppWhenCommandStarts = true, scriptPath = "/home/u/end.sh")
        endActions.save(stored)

        assertEquals(stored, service.settings(caller).orFail().endActions)
    }

    @Test
    fun savingStoresEveryFieldAndKeepsTheHiddenMissValues() {
        autoUploader.save(AutoUploaderSettings(missesForPolling = 5, missWindow = Duration.ofHours(2)))
        val edit = EditSettings(Duration.ofSeconds(20), Duration.ofMinutes(30), Duration.ofSeconds(3), "*.tmp", madeForKidsDefault = true)

        val result = service.saveSettings(caller, edit)

        val expected = SettingsView(Duration.ofSeconds(20), Duration.ofMinutes(30), Duration.ofSeconds(3), "*.tmp", madeForKidsDefault = true)
        assertEquals(UseCaseResult.Success(expected), result)
        assertEquals(
            AutoUploaderSettings(Duration.ofSeconds(3), "*.tmp", Duration.ofSeconds(20), Duration.ofMinutes(30), 5, Duration.ofHours(2)),
            autoUploader.load(),
        )
        assertEquals(TemplateSettings(madeForKidsDefault = true), templates.load())
    }

    /** DEC V1: the end action settings are saved with the rest; a value below a minimum refuses the whole save. */
    @Test
    fun theEndActionSettingsAreSavedWithTheRest() {
        val endSettings = EndActionSettings("backup.sh", closeAppWhenCommandStarts = true, scriptPath = "/home/u/end.sh", closeAppWhenScriptStarts = true)
        val tooLow = EditSettings(Duration.ofMillis(10), null, Duration.ofSeconds(5), "", false, EndActionSettings("other"))

        service.saveSettings(caller, EditSettings(Duration.ofSeconds(10), null, Duration.ofSeconds(5), "", false, endSettings)).orFail()
        val refused = service.saveSettings(caller, tooLow)

        assertEquals(true, refused is UseCaseResult.Failure)
        assertEquals(endSettings, endActions.load())
        assertEquals(endSettings, service.settings(caller).orFail().endActions)
    }

    /** DEC Q120, V1: saving does not check the command or the script; a run with that end action does. */
    @Test
    fun blankEndActionValuesAreStoredAsTheyAre() {
        endActions.save(EndActionSettings("backup.sh", scriptPath = "/home/u/end.sh"))
        val blank = EndActionSettings("   ", scriptPath = "/does/not/exist.sh")

        service.saveSettings(caller, EditSettings(Duration.ofSeconds(10), null, Duration.ofSeconds(5), "", false, blank)).orFail()

        assertEquals(blank, endActions.load())
    }

    /** DEC Q242: the chosen language is read and saved with the rest; null means not chosen yet. */
    @Test
    fun theLanguageIsReadAndSavedWithTheRest() {
        val before = service.settings(caller).orFail().language

        service.saveSettings(caller, EditSettings(Duration.ofSeconds(10), null, Duration.ofSeconds(5), "", false, language = "en")).orFail()

        assertEquals(listOf(null, "en", "en"), listOf(before, ui.load().language, service.settings(caller).orFail().language))
    }

    /** KB4 P7: "Kein Tray-Symbol sichtbar" is read and saved with the language. */
    @Test
    fun noVisibleTrayIsReadAndSavedWithTheRest() {
        val before = service.settings(caller).orFail().noVisibleTray

        service.saveSettings(caller, EditSettings(Duration.ofSeconds(10), null, Duration.ofSeconds(5), "", false, language = "de", noVisibleTray = true)).orFail()

        assertEquals(listOf(false, true, true), listOf(before, ui.load().noVisibleTray, service.settings(caller).orFail().noVisibleTray))
    }

    /** AC4b test 1, P1 (DEC X11): "Darstellung" is read and saved with the rest. */
    @Test
    fun theAppearanceIsReadAndSavedWithTheRest() {
        val before = service.settings(caller).orFail().appearance

        service.saveSettings(caller, EditSettings(Duration.ofSeconds(10), null, Duration.ofSeconds(5), "", false, language = "de", appearance = Appearance.DARK)).orFail()

        assertEquals(listOf(Appearance.SYSTEM, Appearance.DARK, Appearance.DARK), listOf(before, ui.load().appearance, service.settings(caller).orFail().appearance))
    }

    @Test
    fun aSafetyRescanSwitchedOffIsStoredAndReadAsOff() {
        service.saveSettings(caller, EditSettings(Duration.ofSeconds(10), null, Duration.ofSeconds(5), "", madeForKidsDefault = false))

        assertEquals(null, autoUploader.load().safetyRescanInterval)
        assertEquals(null, (service.settings(caller) as UseCaseResult.Success).value.safetyRescanInterval)
    }

    private val valid = EditSettings(Duration.ofSeconds(10), Duration.ofMinutes(10), Duration.ofSeconds(5), "*.part", madeForKidsDefault = true)

    private fun assertRefused(edit: EditSettings, field: String, minimumSeconds: String) {
        val result = service.saveSettings(caller, edit)

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.INVALID_SETTING, listOf(field, minimumSeconds))), result)
        assertEquals(ResultCategory.INVALID_INPUT, result.category)
        assertEquals(AutoUploaderSettings(), autoUploader.load())
        assertEquals(TemplateSettings(), templates.load())
    }

    @Test
    fun aPollingIntervalBelowTwoSecondsIsRefused() {
        assertRefused(valid.copy(pollingInterval = Duration.ofMillis(1999)), "pollingInterval", "2")
    }

    @Test
    fun aSafetyRescanIntervalBelowOneMinuteIsRefused() {
        assertRefused(valid.copy(safetyRescanInterval = Duration.ofSeconds(59)), "safetyRescanInterval", "60")
    }

    @Test
    fun aStabilityPeriodBelowOneSecondIsRefused() {
        assertRefused(valid.copy(stabilityPeriod = Duration.ofMillis(999)), "stabilityPeriod", "1")
    }

    /** DEC P2: the first failing field in the order polling, safety rescan, stability is reported. */
    @Test
    fun theFirstFailingFieldIsReported() {
        assertRefused(valid.copy(safetyRescanInterval = Duration.ZERO, stabilityPeriod = Duration.ZERO), "safetyRescanInterval", "60")
    }

    @Test
    fun exactlyTheMinimumsAreAccepted() {
        val edit = valid.copy(
            pollingInterval = Duration.ofSeconds(2),
            safetyRescanInterval = Duration.ofMinutes(1),
            stabilityPeriod = Duration.ofSeconds(1),
        )

        assertEquals(ResultCategory.SUCCESS, service.saveSettings(caller, edit).category)
    }

    @Test
    fun savingNeedsChangeConfigurationAndReadingNeedsRead() {
        val port = PermissionEnforcement.protect(SettingsPort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        val nobody = CallerContext(CallerKind.WEB_CLIENT, emptySet())

        assertEquals(
            UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))),
            port.saveSettings(reader, valid),
        )
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))), port.settings(nobody))
        assertEquals(TemplateSettings(), templates.load())
        assertEquals(ResultCategory.SUCCESS, port.settings(reader).category)
    }
}
