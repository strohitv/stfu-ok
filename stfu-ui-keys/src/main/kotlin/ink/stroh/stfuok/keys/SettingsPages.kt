package ink.stroh.stfuok.keys

import javafx.beans.DefaultProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.control.ScrollPane
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.StackPane
import javafx.scene.layout.VBox
import javafx.stage.WindowEvent

/** BUG5b: one section of [SettingsPages]: its heading ([text]) and its content (the children). */
class SettingsPage() : VBox(8.0) {
    private val heading: StringProperty = SimpleStringProperty(this, "text", "")

    fun textProperty(): StringProperty = heading
    var text: String
        get() = heading.get()
        set(value) = heading.set(value)

    init {
        // P6: the page reads its heading as its name.
        accessibleTextProperty().bind(heading)
    }

    constructor(text: String, vararg content: Node) : this() {
        this.text = text
        children.addAll(content)
    }
}

/**
 * BUG5b (DEC Q377, docs/test-lists/BUG5.md P4-P8): the settings as a list of their sections on the left and the chosen
 * section's page on the right, in its own ScrollPane, so that the program's buttons at the bottom stay in view. Used by
 * both programs; the pages are written in their FXML. JavaFX thread only.
 */
@DefaultProperty("pages")
class SettingsPages : BorderPane() {
    @FXML lateinit var sections: ListView<SettingsPage>
    @FXML lateinit var scroll: ScrollPane

    val pages: ObservableList<SettingsPage> = FXCollections.observableArrayList()

    /** P6: the list's spoken name, written in the program's FXML from its bundle. */
    var sectionsName: String
        get() = sections.accessibleText.orEmpty()
        set(value) {
            sections.accessibleText = value
        }

    /** The page shown now. */
    var shownPage: SettingsPage? = null
        private set

    /** Every page in its holder; only the shown page's holder is visible. */
    private val holders = mutableMapOf<SettingsPage, StackPane>()
    private val stack = StackPane()

    init {
        FXMLLoader(SettingsPages::class.java.getResource("/ui/keys/settings-pages.fxml")).apply {
            setRoot(this@SettingsPages)
            setController(this@SettingsPages)
            load()
        }
        scroll.content = stack
        sections.setCellFactory {
            object : ListCell<SettingsPage>() {
                override fun updateItem(item: SettingsPage?, empty: Boolean) {
                    super.updateItem(item, empty)
                    text = if (empty) null else item?.text
                }
            }
        }
        sections.selectionModel.selectedItemProperty().addListener { _, _, page -> page?.let(::show) }
        pages.addListener(ListChangeListener { refresh() })
        sceneProperty().addListener { _, _, scene -> scene?.let(::focusListWhenShown) }
        addEventFilter(KeyEvent.KEY_PRESSED, ::switchPages)
    }

    /** P5, as the tabs (DEC Q337 a): Strg+Bild ab / Strg+Bild auf show the next / previous page from anywhere in it. */
    private fun switchPages(event: KeyEvent) {
        if (!event.isShortcutDown || event.isShiftDown || event.isAltDown) return
        val selection = sections.selectionModel
        when (event.code) {
            KeyCode.PAGE_DOWN -> selection.selectNext()
            KeyCode.PAGE_UP -> selection.selectPrevious()
            else -> return
        }
        event.consume()
    }

    /** P8: shows the page that holds [node] and focuses it. */
    fun showPageOf(node: Node) {
        val page = generateSequence(node) { it.parent }.filterIsInstance<SettingsPage>().firstOrNull { it in pages } ?: return
        sections.selectionModel.select(page)
        node.requestFocus()
    }

    private fun refresh() {
        stack.children.setAll(pages.map { page -> holders.getOrPut(page) { holder(page) } })
        // P7: a page the program does not show (Legacy C# Support off Windows) is not listed.
        sections.items.setAll(pages.filter { it.isVisible })
        if (sections.selectionModel.selectedItem !in sections.items) sections.selectionModel.selectFirst()
    }

    private fun holder(page: SettingsPage): StackPane {
        page.visibleProperty().addListener { _, _, _ -> refresh() }
        return StackPane(page).apply { isVisible = false }
    }

    private fun show(page: SettingsPage) {
        shownPage = page
        holders.forEach { (each, holder) -> holder.isVisible = each === page }
    }

    /** P5: opened, the list has the focus. */
    private fun focusListWhenShown(scene: Scene) {
        scene.windowProperty().addListener { _, _, window ->
            window?.addEventHandler(WindowEvent.WINDOW_SHOWN) { sections.requestFocus() }
        }
        scene.window?.addEventHandler(WindowEvent.WINDOW_SHOWN) { sections.requestFocus() }
    }
}
