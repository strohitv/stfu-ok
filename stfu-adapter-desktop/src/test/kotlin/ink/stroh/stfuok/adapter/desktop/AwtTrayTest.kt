package ink.stroh.stfuok.adapter.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** DEC E3: until packaging brings the app icon, the tray icon is drawn in code; works without a display. */
class AwtTrayTest {

    @Test
    fun theIconIsSixteenPixelsSquareAndNotEmpty() {
        val image = AwtTray.icon()

        val opaque = (0 until 16).sumOf { x -> (0 until 16).count { y -> image.getRGB(x, y) ushr 24 == 0xFF } }
        assertEquals(listOf(16, 16), listOf(image.width, image.height))
        assertTrue(opaque > 16 * 16 / 2, "only $opaque opaque pixels")
    }
}
