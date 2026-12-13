package ink.stroh.stfuok.adapter.ui.host

import java.util.Properties

/**
 * Makes JavaFX draw at Swing's scale in the Swing host, before the JavaFX toolkit starts. On Linux JavaFX reads
 * fractional scales from Xft.dpi (KDE at 125 % gives 1.25), Swing only whole ones (1.0); JFXPanel then copies rows of
 * the 1.25 rendering into a 1.0 image and fails with a BufferOverflowException, so the content is not drawn.
 */
object FxScale {
    private const val GTK_SCALE = "glass.gtk.uiScale"

    /** On Linux, sets JavaFX's GTK scale to [awtScale] unless it was given; Windows and macOS agree already. */
    fun align(osName: String, properties: Properties, awtScale: () -> Double) {
        if (!osName.startsWith("Linux")) return
        if (properties.getProperty(GTK_SCALE) == null) properties.setProperty(GTK_SCALE, awtScale().toString())
    }
}
