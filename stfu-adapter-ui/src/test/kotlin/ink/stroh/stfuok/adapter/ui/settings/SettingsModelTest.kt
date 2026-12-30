package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.port.inbound.EditSettings
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.SettingsView
import java.time.Duration
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * One settings dialog (DEC Q151, P6, P7): read on open, save, cancel. Port calls run on the core executor, property
 * changes and reports on the JavaFX one; both executors run at once and mark where.
 */
class SettingsModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val port = FakeSettingsPort { where == "core" }
    private val reported = mutableListOf<String>()

    private val updates = ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort { where == "core" }
    private fun model() = SettingsModel(port, updates, FakePlaylistServiceConnectionPort { where == "core" }, messages, marking("core"), marking("fx")).apply {
        onOpen = { reported += "$where open" }
        onError = { reported += "$where $it" }
        onClose = { reported += "$where close" }
    }

    /** DEC P6: seconds, minutes (rounded up), the rescan switch, the ignore list and the made-for-kids default. */
    @Test
    fun openingReadsTheSettingsAndFillsTheFields() {
        port.stored = SettingsView(Duration.ofSeconds(30), Duration.ofSeconds(150), Duration.ofSeconds(7), "*.part", madeForKidsDefault = true)
        val model = model()

        model.open()

        assertEquals(listOf("settings"), port.calls)
        assertEquals(
            listOf<Any>(30, true, 3, 7, "*.part", true),
            listOf<Any>(
                model.pollingSeconds.get(), model.safetyRescanOn.get(), model.safetyRescanMinutes.get(), model.stabilitySeconds.get(),
                model.ignoredFiles.get(), model.madeForKidsDefault.get(),
            ),
        )
        assertEquals(listOf("fx open"), reported)
    }

    /** DEC P6: with the rescan off the minutes stay at the default of 10. */
    @Test
    fun aSwitchedOffRescanKeepsTenMinutes() {
        port.stored = port.stored.copy(safetyRescanInterval = null)
        val model = model()

        model.open()

        assertEquals(false to 10, model.safetyRescanOn.get() to model.safetyRescanMinutes.get())
    }

    /** DEC P7: "Speichern" hands Durations to the port on the core executor and closes on success. */
    @Test
    fun savingConvertsTheFieldsAndClosesOnSuccess() {
        val model = model()
        model.open()
        model.pollingSeconds.set(20)
        model.safetyRescanMinutes.set(30)
        model.stabilitySeconds.set(3)
        model.ignoredFiles.set("*.tmp")
        model.madeForKidsDefault.set(true)

        model.save()

        assertEquals(listOf("settings", "saveSettings"), port.calls)
        assertEquals(
            listOf(EditSettings(Duration.ofSeconds(20), Duration.ofMinutes(30), Duration.ofSeconds(3), "*.tmp", madeForKidsDefault = true)),
            port.saved,
        )
        assertEquals(listOf("fx open", "fx close"), reported)
    }

    /** DEC V1: the command line, the script and their close options are shown and saved with the rest. */
    @Test
    fun theEndActionSettingsAreShownAndSaved() {
        port.stored = port.stored.copy(endActions = EndActionSettings("backup.sh", closeAppWhenCommandStarts = true, scriptPath = "/home/u/end.sh"))
        val model = model()
        model.open()
        val shown = listOf<Any>(model.commandLine.get(), model.closeAppWhenCommandStarts.get(), model.scriptPath.get(), model.closeAppWhenScriptStarts.get())
        model.commandLine.set("echo fertig")
        model.closeAppWhenScriptStarts.set(true)

        model.save()

        assertEquals(listOf<Any>("backup.sh", true, "/home/u/end.sh", false), shown)
        assertEquals(EndActionSettings("echo fertig", true, "/home/u/end.sh", true), port.saved.single().endActions)
    }

    /** DEC Q31b, P6: a switched-off rescan is saved as no interval. */
    @Test
    fun aSwitchedOffRescanIsSavedAsNoInterval() {
        val model = model()
        model.open()
        model.safetyRescanOn.set(false)

        model.save()

        assertEquals(listOf(null), port.saved.map { it.safetyRescanInterval })
    }

    /** DEC P2, P7: INVALID_SETTING names the field by its German label; the dialog stays open. */
    @Test
    fun aRefusedSaveShowsTheErrorWithTheFieldLabelAndStaysOpen() {
        port.saveRefusal = UseCaseError(ErrorCode.INVALID_SETTING, listOf("pollingInterval", "2"))
        val model = model()
        model.open()

        model.save()

        assertEquals(listOf("fx open", "fx Das Abfrageintervall muss mindestens 2 s betragen."), reported)
    }

    @Test
    fun everyFieldHasItsLabelInTheError() {
        val texts = listOf("safetyRescanInterval" to "60", "stabilityPeriod" to "1").map { (field, minimum) ->
            port.saveRefusal = UseCaseError(ErrorCode.INVALID_SETTING, listOf(field, minimum))
            reported.clear()
            model().save()
            reported.single()
        }

        assertEquals(
            listOf(
                "fx Das Intervall der zusätzlichen Durchsuchung muss mindestens 60 s betragen.",
                "fx Die Wartezeit für fertige Dateien muss mindestens 1 s betragen.",
            ),
            texts,
        )
    }

    private val legacy = ink.stroh.stfuok.adapter.ui.FakeLegacyCSharpSupportPort { where == "core" }

    /** CS6: a settings dialog with Legacy C# Support, on Windows or not. */
    private fun legacyModel(windows: Boolean, core: Executor = marking("core")) = SettingsModel(
        port, updates, FakePlaylistServiceConnectionPort { where == "core" }, messages, core, marking("fx"),
        legacyCSharpSupport = legacy, windows = windows,
    ).apply {
        onError = { reported += "$where $it" }
        onClose = { reported += "$where close" }
    }

    /** CS6 test 5, P9: the folder and its check are read when the dialog opens; the folder is saved after the other settings. */
    @Test
    fun onWindowsTheFolderIsReadWithItsCheckAndSavedAfterTheOtherSettings() {
        legacy.folder = "C:\\stfu"
        val missing = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.PROGRAM, "C:\\stfu")
        legacy.answer = missing
        val model = legacyModel(windows = true)

        model.open()
        val read = listOf("${model.legacyCSharp.available.get()}", model.legacyCSharp.folder.get(), model.legacyCSharp.result.get())
        model.legacyCSharp.folder.set("D:\\alt stfu")
        model.save()

        assertEquals(listOf("true", "C:\\stfu", ink.stroh.stfuok.adapter.ui.templates.LegacyCSharpTexts.message(missing, messages)), read)
        assertEquals(listOf("folder", "requirements", "saveFolder D:\\alt stfu"), legacy.calls)
        assertEquals(listOf("fx close"), reported)
    }

    /** CS6 test 5, P9: met requirements say so; a refused save of the settings saves no folder; a refused folder keeps it open. */
    @Test
    fun theFolderIsSavedOnlyAfterTheOtherSettingsAndARefusalKeepsTheDialogOpen() {
        val model = legacyModel(windows = true)
        model.open()
        val met = model.legacyCSharp.result.get()

        port.saveRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))
        model.save()
        val afterRefusedSettings = legacy.calls.toList()
        port.saveRefusal = null
        legacy.refusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS"))
        reported.clear()
        model.save()

        assertEquals(messages.text("legacyCSharp.met"), met)
        assertEquals(listOf("folder", "requirements"), afterRefusedSettings)
        assertEquals(listOf("fx " + messages.text(legacy.refusal!!.message)), reported)
    }

    private fun missing(folder: String) =
        ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.PROGRAM, folder)

    private fun answerText(check: ink.stroh.stfuok.core.domain.LegacyCSharpCheck) =
        ink.stroh.stfuok.adapter.ui.templates.LegacyCSharpTexts.message(check, messages).ifEmpty { messages.text("legacyCSharp.met") }

    /** BUG4 test 4: a folder entered in the group is checked at once (not only when the dialog opens). */
    @Test
    fun anEnteredFolderIsCheckedAndItsAnswerShown() {
        legacy.folder = "C:\\stfu"
        val model = legacyModel(windows = true)
        model.open()
        legacy.calls.clear()
        legacy.answers["D:\\alt stfu"] = missing("D:\\alt stfu")
        val shown = mutableListOf<String>()
        model.legacyCSharp.result.addListener { _, _, text -> shown += text }

        model.legacyCSharp.enter("D:\\alt stfu")

        assertEquals(listOf("check D:\\alt stfu"), legacy.calls)
        assertEquals(listOf(messages.text("legacyCSharp.checking"), answerText(missing("D:\\alt stfu"))), shown)
        assertEquals("D:\\alt stfu", model.legacyCSharp.folder.get())
    }

    /** BUG4 test 5, P4: the folder checked last (also the saved one, checked when the dialog opens) is not checked again. */
    @Test
    fun theFolderCheckedLastIsNotCheckedAgain() {
        legacy.folder = "C:\\stfu"
        val model = legacyModel(windows = true)
        model.open()
        legacy.calls.clear()

        model.legacyCSharp.enter("C:\\stfu")
        model.legacyCSharp.enter("D:\\alt stfu")
        model.legacyCSharp.enter("D:\\alt stfu")

        assertEquals(listOf("check D:\\alt stfu"), legacy.calls)
    }

    /** BUG4 test 6, P3: only the answer for the folder in the field now is shown; an older answer that comes late is dropped. */
    @Test
    fun anAnswerForAnOlderFolderThatComesLateIsDropped() {
        val pending = mutableListOf<Runnable>()
        val model = legacyModel(windows = true, core = Executor { pending += it })
        fun runPending(order: (List<Runnable>) -> List<Runnable> = { it }) {
            val now = order(pending.toList())
            pending.clear()
            now.forEach { marking("core").execute(it) }
        }
        model.open()
        while (pending.isNotEmpty()) runPending()
        legacy.answers["D:\\erst"] = missing("D:\\erst")
        legacy.answers["E:\\dann"] = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Met

        model.legacyCSharp.enter("D:\\erst")
        model.legacyCSharp.enter("E:\\dann")
        runPending { it.reversed() }

        assertEquals(answerText(ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Met), model.legacyCSharp.result.get())
    }

    /** BUG4 test 7: where the group is not available (not Windows), an entered folder is not checked. */
    @Test
    fun withoutTheGroupAnEnteredFolderIsNotChecked() {
        val model = legacyModel(windows = false)
        model.open()

        model.legacyCSharp.enter("D:\\alt stfu")

        assertEquals(emptyList(), legacy.calls)
    }

    /** BUG5 test 17 (BUG5b P8): every refusal that names a field tells which, before its message. */
    @Test
    fun aRefusalTellsTheFieldItNamesBeforeItsMessage() {
        val model = legacyModel(windows = true)
        val told = mutableListOf<String>()
        model.onRefusedField = { told += "field $it" }
        model.onError = { told += "message" }
        model.open()

        port.saveRefusal = UseCaseError(ErrorCode.INVALID_SETTING, listOf("stabilityPeriod", "1"))
        model.save()
        port.saveRefusal = null
        model.playlistService.enabled.set(true)
        model.playlistService.address.set("")
        model.save()
        model.playlistService.enabled.set(false)
        legacy.refusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS"))
        model.save()

        assertEquals(
            listOf("field stabilityPeriod", "message", "field playlistServiceAddress", "message", "field legacyCSharpFolder", "message"),
            told,
        )
    }

    /** CS6 test 6, Q362: on macOS and Linux no group, and nothing of it is read or saved. */
    @Test
    fun onOtherSystemsThereIsNoGroupAndNoFolderIsSaved() {
        val model = legacyModel(windows = false)

        model.open()
        model.save()

        assertEquals(false, model.legacyCSharp.available.get())
        assertEquals(emptyList(), legacy.calls)
    }

    @Test
    fun anyOtherRefusalShowsItsGermanText() {
        port.saveRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))

        model().save()

        assertEquals(listOf("fx " + messages.text(port.saveRefusal!!.message)), reported)
    }

    /** DEC P7: a failed read shows the error instead of the dialog. */
    @Test
    fun aFailedReadReportsTheErrorAndDoesNotOpen() {
        port.readRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))

        model().open()

        assertEquals(listOf("fx " + messages.text(port.readRefusal!!.message)), reported)
    }

    /** DEC W3: group "Updates" shows the two Updater options and saves them with "Speichern". */
    @Test
    fun theUpdaterOptionsAreShownAndSaved() {
        updates.options = ink.stroh.stfuok.core.port.inbound.UpdaterOptions(showReleaseNotes = true, includePreReleases = false)
        val model = model()
        model.open()
        val shown = listOf(model.showReleaseNotes.get(), model.includePreReleases.get())
        model.includePreReleases.set(true)

        model.save()

        assertEquals(listOf(true, false), shown)
        assertEquals(listOf("options", "changeOptions true true"), updates.calls)
    }

    /** DEC Q242: the stored language, else the one the app runs in; untouched, nothing stored stays nothing. */
    @Test
    fun theLanguageIsShownAndSavedOnlyWhenChosen() {
        val model = model()
        model.open()
        val shown = model.language.get()
        model.save()
        port.stored = port.stored.copy(language = "de")
        model.open()
        model.language.set("en")

        model.save()

        assertEquals("de", shown)
        assertEquals(listOf(null, "en"), port.saved.map { it.language })
    }

    /**
     * DEC X5, Q247, Q249: saving another language stores it, then switches the app's texts on the JavaFX thread before
     * closing; a refused save does not switch.
     */
    @Test
    fun savingAnotherLanguageSwitchesTheApp() {
        val switched = mutableListOf<String>()
        messages.onSwitch { switched += "$where ${it.language}" }
        val model = model()
        model.open()
        model.language.set("en")
        port.saveRefusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))
        model.save()
        val afterRefusal = switched.toList()
        port.saveRefusal = null

        model.save()

        assertEquals(emptyList(), afterRefusal)
        assertEquals(listOf("fx en"), switched)
        assertEquals("fx close", reported.last())
        assertEquals("File", messages.text("menu.file"))
    }
}
