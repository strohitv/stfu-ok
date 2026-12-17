package ink.stroh.stfuok.adapter.ui.host

import java.awt.Dimension
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The size the main window asks for (DEC R1, R2). Checked here exactly, because the real window can come out a few
 * pixels smaller on X11 when Java corrects its guessed frame border (SwingHostIT only checks that it fits).
 */
class InitialSizeTest {
    @Test
    fun theConfiguredSizeIsKeptWhenItFits() {
        assertEquals(Dimension(1024, 720), initialSize(Dimension(1024, 720), Rectangle(0, 0, 1920, 1040)))
    }

    @Test
    fun widthAndHeightAreEachLimitedToTheUsableArea() {
        assertEquals(
            listOf(Dimension(800, 600), Dimension(800, 720), Dimension(1024, 677)),
            listOf(Rectangle(0, 0, 800, 600), Rectangle(0, 0, 800, 1040), Rectangle(0, 25, 1440, 677))
                .map { initialSize(Dimension(1024, 720), it) },
        )
    }
}
