package ink.stroh.stfuok.adapter.ui.update

import javafx.application.Platform
import javafx.scene.layout.StackPane
import javafx.scene.web.WebView

/**
 * The release notes in a WebView (DEC Q224): HTML as published; a followed link goes to [openLink] (the system
 * browser) and the notes are shown again. JavaFX thread only.
 */
class NotesView(private val openLink: (String) -> Unit) : StackPane() {
    val webView = WebView()
    private var html = ""

    init {
        children.setAll(webView)
        webView.engine.locationProperty().addListener { _, _, location ->
            if (location != null && (location.startsWith("http://") || location.startsWith("https://") || location.startsWith("mailto:"))) {
                openLink(location)
                // Not inside the listener: the started load would win over it.
                Platform.runLater { webView.engine.loadContent(html) }
            }
        }
    }

    fun show(html: String) {
        this.html = html
        webView.engine.loadContent(html)
    }
}
