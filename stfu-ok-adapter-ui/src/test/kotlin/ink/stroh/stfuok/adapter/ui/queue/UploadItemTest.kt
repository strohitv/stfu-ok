package ink.stroh.stfuok.adapter.ui.queue

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.image.WritableImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The upload item component (spec/04, analysis/02 C2): fx:root, presentation only, bound to a view model. */
class UploadItemTest {
    private val bundle = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME).bundle

    private fun model(id: Long = 1, title: String = "Video") = UploadItemViewModel(id).apply {
        this.title.set(title)
        status.set("Lade Video hoch: 30 %")
        detail.set("Bisher benötigt: 00:01:00, verbleibende Zeit: 00:02:00")
        progress.set(0.3)
    }

    @Test
    fun itShowsWhatItsViewModelHolds() {
        val image = WritableImage(4, 2)
        val shown = FxThread.run {
            val item = UploadItem(bundle)
            val model = model()
            item.bind(model)
            val placeholderBefore = item.noThumbnail.isVisible
            model.thumbnail.set(image)
            listOf(item.title.text, item.status.text, item.detail.text, item.progress.progress, placeholderBefore, item.noThumbnail.isVisible, item.thumbnail.image)
        }

        assertEquals(listOf("Video", "Lade Video hoch: 30 %", "Bisher benötigt: 00:01:00, verbleibende Zeit: 00:02:00", 0.3, true, false), shown.dropLast(1))
        assertSame(image, shown.last())
    }

    /** A cell reuses its component: binding another view model lets go of the old one; null empties it. */
    @Test
    fun bindingAnotherViewModelLetsGoOfTheOldOne() {
        val shown = FxThread.run {
            val item = UploadItem(bundle)
            val first = model(1, "Erstes")
            item.bind(first)
            item.bind(model(2, "Zweites"))
            first.title.set("geändert")
            val second = item.title.text
            item.bind(null)
            listOf(second, item.title.text, item.status.text, item.progress.progress)
        }

        assertEquals(listOf("Zweites", "", "", 0.0), shown)
    }

    /** DEC Q140, Q141: the menu shows what the view model offers and follows it; a choice goes to the handlers. */
    @Test
    fun theMenuOffersTheActionsOfItsViewModel() {
        val chosen = mutableListOf<String>()
        val shown = FxThread.run {
            val item = UploadItem(bundle)
            val model = model().apply { actions.addAll(listOf(ItemAction.PAUSE, ItemAction.CANCEL, ItemAction.REMOVE)); skipped.set(true); skipEnabled.set(true) }
            item.onAction = { m, action -> chosen += "${m.entryId} $action" }
            item.onSkip = { m, skip -> chosen += "${m.entryId} skip $skip" }
            item.bind(model)
            fun visible() = item.actions.items.filter { it.isVisible }.map { it.text }
            val before = visible()
            item.pauseItem.fire()
            item.skipItem.fire()
            model.actions.remove(ItemAction.PAUSE)
            model.actions.add(ItemAction.START)
            listOf(before, visible(), item.skipItem.isDisable)
        }

        assertEquals(listOf("Pausieren", "Überspringen", "Abbrechen", "Aus der Liste entfernen"), shown[0])
        assertEquals(listOf("Starten", "Überspringen", "Abbrechen", "Aus der Liste entfernen"), shown[1])
        assertEquals(false, shown[2])
        assertEquals(listOf("1 PAUSE", "1 skip false"), chosen)
    }

    /** DEC N5, analysis/02 C2: the move entries with the old texts follow the view model and go to the handler. */
    @Test
    fun theMoveEntriesFollowTheViewModel() {
        val chosen = mutableListOf<String>()
        val shown = FxThread.run {
            val item = UploadItem(bundle)
            val model = model().apply { actions.addAll(listOf(ItemAction.MOVE_DOWN, ItemAction.REMOVE)) }
            item.onAction = { m, action -> chosen += "${m.entryId} $action" }
            item.bind(model)
            fun visible() = item.actions.items.filter { it.isVisible }.map { it.text }
            val before = visible()
            item.moveDownItem.fire()
            model.actions.add(ItemAction.MOVE_UP)
            val after = visible()
            item.moveUpItem.fire()
            listOf(before, after)
        }

        assertEquals(listOf("Überspringen", "Nach unten schieben", "Aus der Liste entfernen"), shown[0])
        assertEquals(listOf("Überspringen", "Nach oben schieben", "Nach unten schieben", "Aus der Liste entfernen"), shown[1])
        assertEquals(listOf("1 MOVE_DOWN", "1 MOVE_UP"), chosen)
    }

    /** DEC M4: the state's CSS class follows the view model; the previous one is removed. */
    @Test
    fun theStateStyleClassFollowsTheViewModel() {
        val classes = FxThread.run {
            val item = UploadItem(bundle)
            fun states() = item.styleClass.filter { it.startsWith("upload-state-") }
            val model = model().apply { styleClass.set("upload-state-running") }
            item.bind(model)
            val running = states()
            model.styleClass.set("upload-state-paused")
            val paused = states()
            item.bind(model(2).apply { styleClass.set("upload-state-error") })
            val other = states()
            item.bind(null)
            listOf(running, paused, other, states())
        }

        assertEquals(listOf(listOf("upload-state-running"), listOf("upload-state-paused"), listOf("upload-state-error"), emptyList()), classes)
    }

    /** spec/04: usable from other FXML files and Scene Builder, which create it without arguments; the app's bundle. */
    @Test
    fun withoutArgumentsItTakesTheBundleOfTheApp() {
        val before = UiBundle.current
        UiBundle.current = object : java.util.ListResourceBundle() {
            override fun getContents() = bundle.keySet().map { arrayOf<Any>(it, "[[${bundle.getString(it)}]]") }.toTypedArray()
        }
        try {
            assertEquals("[[Aktionen]]", FxThread.run { UploadItem().actions.text })
        } finally {
            UiBundle.current = before
        }
    }

    /** DEC W2: "Details bearbeiten" shows with its action and hands it on. */
    @Test
    fun editingTheDetailsIsAMenuEntry() {
        val chosen = mutableListOf<String>()
        val shown = FxThread.run {
            val item = UploadItem(bundle)
            val model = model().apply { actions.addAll(listOf(ItemAction.EDIT_DETAILS, ItemAction.REMOVE)) }
            item.onAction = { m, action -> chosen += "${m.entryId} $action" }
            item.bind(model)
            item.editItem.fire()
            item.actions.items.filter { it.isVisible }.map { it.text }
        }

        assertEquals(listOf("Überspringen", "Details bearbeiten", "Aus der Liste entfernen"), shown)
        assertEquals(1, chosen.size)
        assertEquals(true, chosen.single().endsWith("EDIT_DETAILS"))
    }

    /** KB4 test 3, Q346 a: the "Aktionen" button is centered vertically in the entry, whatever its texts. */
    @Test
    fun theActionsButtonIsCenteredVertically() {
        val (centers, entry) = FxThread.run {
            val item = UploadItem(bundle)
            item.bind(model(title = "Ein Titel, der so lang ist, dass er in diesem schmalen Eintrag auf mehrere Zeilen umbricht"))
            javafx.scene.Scene(item, 400.0, 200.0)
            item.applyCss()
            item.layout()
            val bounds = item.actions.boundsInParent
            (bounds.minY + bounds.height / 2) to item.height / 2
        }

        assertEquals(entry, centers, 1.0)
    }

    /** AC3 test 10, 6, P8: a screen reader reads the entry as its video's title and state, the thumbnail with the title. */
    @Test
    fun theEntryIsNamedWithTitleAndStateAndTheThumbnailWithTheTitle() {
        val names = FxThread.run {
            val item = UploadItem(bundle)
            val model = model(title = "Mein Video")
            item.bind(model)
            val first = listOf(item.accessibleText, item.thumbnail.accessibleText)
            model.status.set("Fertig hochgeladen")
            model.title.set("Anderes Video")
            val changed = listOf(item.accessibleText, item.thumbnail.accessibleText)
            item.bind(null)
            first + changed + listOf(item.accessibleText, item.thumbnail.accessibleText)
        }

        assertEquals(
            listOf(
                "Mein Video, Lade Video hoch: 30 %", "Vorschaubild: Mein Video",
                "Anderes Video, Fertig hochgeladen", "Vorschaubild: Anderes Video",
                null, null,
            ),
            names,
        )
    }

    /** AC3 test 4: an entry with data has no gap for a screen reader. */
    @Test
    fun anEntryWithDataHasNoGaps() {
        val gaps = FxThread.run {
            val item = UploadItem(bundle).also { it.bind(model()) }
            javafx.scene.Scene(item, 800.0, 200.0)
            item.applyCss()
            item.layout()
            ink.stroh.stfuok.keys.AccessibilityAudit.audit(item).filter { it.kind.name in setOf("NO_NAME", "NO_LABEL", "NO_HELP") }
        }

        assertEquals(emptyList(), gaps)
    }

    /** AC4 test 5, P2: in every state of the light palette the entry's texts are at least 4.5:1 on the state's colour. */
    @Test
    fun theTextsHaveTheirContrastInEveryState() {
        val states = listOf("not-started", "running", "successful", "error", "paused", "broke", "quota-reached", "canceled", "interrupted")
        val palettes = listOf(ink.stroh.stfuok.keys.Palettes.LIGHT, ink.stroh.stfuok.keys.Palettes.DARK, ink.stroh.stfuok.keys.Palettes.OWN_HIGH_CONTRAST)
        val weak = FxThread.run {
            palettes.flatMap { palette -> states.map { palette to it } }.flatMap { (palette, state) ->
                val item = UploadItem(bundle).also { it.bind(model()) }
                item.styleClass += "upload-state-$state"
                javafx.scene.Scene(item, 800.0, 200.0).stylesheets += palette
                item.applyCss()
                item.layout()
                ink.stroh.stfuok.keys.AccessibilityAudit.audit(item).filter { it.kind.name == "LOW_CONTRAST" }.map { "${palette.substringAfterLast('/')} $state: ${it.node} ${it.detail}" }
            }
        }

        assertEquals(emptyList(), weak)
    }
}
