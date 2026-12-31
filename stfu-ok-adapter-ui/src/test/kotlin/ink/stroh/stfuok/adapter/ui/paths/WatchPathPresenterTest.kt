package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a watched directory looks in the tab (DEC Q161, Q162, T5). */
class WatchPathPresenterTest {
    private val presenter = WatchPathPresenter(UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME), ZoneId.of("Europe/Berlin"))
    private val names = mapOf(TemplateId(1) to "Let's Play")

    private fun view(
        templateId: TemplateId = TemplateId(1),
        order: SearchOrder = SearchOrder.SIZE_LARGEST_FIRST,
        lastFile: String? = null,
        lastAt: Instant? = null,
    ) = WatchPathView(
        WatchPathId(4), AccountId("a"), "/videos/lp", templateId, "*.mp4;*.mkv", recursive = true, includeHidden = false,
        inactive = false, searchOrder = order, moveAfterUpload = true, moveTarget = "/videos/done", lastDetectedFile = lastFile,
        lastDetectedAt = lastAt,
    )

    @Test
    fun aRowShowsEverySettingTheModeAndTheLastDetectedFile() {
        val row = presenter.row(view(lastFile = "/videos/lp/Folge 3.mp4", lastAt = Instant.parse("2026-12-17T10:15:30Z")), names, DirectoryMode.NATIVE)

        assertEquals(
            WatchPathRow(
                WatchPathId(4),
                "/videos/lp",
                "Filter: *.mp4;*.mkv · Template: Let's Play · Reihenfolge: Dateigröße (größtes Video zuerst)",
                "Unterverzeichnisse: Ja · Versteckte: Nein · Inaktiv: Nein · Verschieben: Ja",
                "Native Überwachung",
                "Zuletzt gefunden: Folge 3.mp4 am 17.12.2026 um 11:15",
            ),
            row,
        )
    }

    /** DEC Q162, Q164: the empty or an unknown template, every mode, no mode, no detected file. */
    @Test
    fun theOtherTemplatesModesAndNoDetectedFileHaveTheirTexts() {
        val rows = listOf(DirectoryMode.POLLING, DirectoryMode.UNAVAILABLE, null).map { presenter.row(view(Template.EMPTY_ID), names, it) }

        assertEquals(listOf("Regelmäßige Abfrage", "Nicht erreichbar", "Nicht überwacht"), rows.map { it.mode })
        assertEquals("Noch kein Video gefunden", rows.first().lastDetected)
        assertEquals(
            List(2) { "Filter: *.mp4;*.mkv · Template: Leeres Standardtemplate · Reihenfolge: Dateigröße (größtes Video zuerst)" },
            listOf(Template.EMPTY_ID, TemplateId(9)).map { presenter.row(view(it), names, null).details },
        )
    }

    /** DEC T5: the eight search orders of the old dialog. */
    @Test
    fun everySearchOrderHasTheOldText() {
        assertEquals(
            listOf(
                "Dateiname (aufsteigend)", "Dateiname (absteigend)", "Erstelldatum (ältestes Video zuerst)",
                "Erstelldatum (neustes Video zuerst)", "Änderungsdatum (ältestes Video zuerst)", "Änderungsdatum (neustes Video zuerst)",
                "Dateigröße (kleinstes Video zuerst)", "Dateigröße (größtes Video zuerst)",
            ),
            SearchOrder.entries.map(presenter::orderText),
        )
    }
}
