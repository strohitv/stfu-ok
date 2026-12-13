package ink.stroh.stfuok.adapter.ui.host

import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * JavaFX in the Swing host must draw at Swing's scale. On Linux JavaFX takes fractional scales from Xft.dpi (125 %
 * on KDE gives 1.25) while Swing only knows whole ones (1.0), and JFXPanel then copies 1.25-scaled rows into a 1.0
 * image (BufferOverflowException, content not drawn).
 */
class FxScaleTest {
    private val properties = Properties()

    @Test
    fun onLinuxJavaFxTakesTheScaleOfSwing() {
        FxScale.align("Linux", properties) { 1.0 }

        assertEquals("1.0", properties.getProperty("glass.gtk.uiScale"))
    }

    @Test
    fun aScaleGivenByTheUserStays() {
        properties.setProperty("glass.gtk.uiScale", "2")

        FxScale.align("Linux", properties) { 1.0 }

        assertEquals("2", properties.getProperty("glass.gtk.uiScale"))
    }
}
