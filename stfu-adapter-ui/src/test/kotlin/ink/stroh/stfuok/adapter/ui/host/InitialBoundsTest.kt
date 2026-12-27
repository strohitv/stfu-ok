package ink.stroh.stfuok.adapter.ui.host

import javafx.geometry.Rectangle2D
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The bounds the main window has when it is not maximized (DEC R1, R2, AC2c P2): the configured size, limited to the
 * usable screen area, centered on it. Checked here exactly; StageHostIT only checks that the real window fits.
 */
class InitialBoundsTest {
    @Test
    fun theConfiguredSizeIsKeptWhenItFitsAndCenteredOnTheUsableArea() {
        assertEquals(Rectangle2D(448.0, 160.0, 1024.0, 720.0), initialBounds(1024.0, 720.0, Rectangle2D(0.0, 0.0, 1920.0, 1040.0)))
    }

    @Test
    fun widthAndHeightAreEachLimitedToTheUsableArea() {
        assertEquals(
            listOf(Rectangle2D(0.0, 0.0, 800.0, 600.0), Rectangle2D(0.0, 160.0, 800.0, 720.0), Rectangle2D(208.0, 25.0, 1024.0, 677.0)),
            listOf(Rectangle2D(0.0, 0.0, 800.0, 600.0), Rectangle2D(0.0, 0.0, 800.0, 1040.0), Rectangle2D(0.0, 25.0, 1440.0, 677.0))
                .map { initialBounds(1024.0, 720.0, it) },
        )
    }
}
