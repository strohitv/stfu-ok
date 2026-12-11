package ink.stroh.stfuok.adapter.image

import org.junit.jupiter.api.io.TempDir
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Thumbnail previews for the views and mails (SC2, DEC Q105): like the old ThumbnailLoader, but the aspect ratio is kept. */
class ImageIoThumbnailPreviewTest {

    @TempDir
    lateinit var directory: Path

    private val previews = ImageIoThumbnailPreview()

    /** A one-coloured image of [width] x [height] in [format], written by the JDK. */
    private fun image(name: String, format: String, width: Int, height: Int, color: Color = Color.RED): String {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply { this.color = color; fillRect(0, 0, width, height); dispose() }
        val file = directory.resolve(name)
        check(ImageIO.write(image, format, file.toFile())) { "no writer for $format" }
        return file.toString()
    }

    private fun decoded(png: ByteArray?): BufferedImage = assertNotNull(ImageIO.read(ByteArrayInputStream(assertNotNull(png))))

    /** "transparent" or the colour as RGB hex, for a pixel of [image]. */
    private fun pixel(image: BufferedImage, x: Int, y: Int): String {
        val argb = image.getRGB(x, y)
        return if (argb ushr 24 == 0) "transparent" else "%06x".format(argb and 0xFFFFFF)
    }

    /** analysis/03 3.3 (192x108 in mails): a wide image fills the width, with transparent bands above and below. */
    @Test
    fun aWideImageFitsTheBoxWithTransparentBandsAboveAndBelow() {
        val preview = decoded(previews.preview(image("wide.png", "png", 200, 100), 192, 108))

        assertEquals(192 to 108, preview.width to preview.height)
        assertEquals(
            listOf("transparent", "ff0000", "ff0000", "transparent"),
            listOf(5, 6, 101, 102).map { y -> pixel(preview, 96, y) },
        )
    }

    /** DEC Q105 (2a): no picture for a missing file; the view or mail shows its own placeholder. */
    @Test
    fun aMissingFileGivesNoPreview() {
        assertNull(previews.preview(directory.resolve("fehlt.png").toString(), 192, 108))
    }

    /** DEC Q105 (2a): a file that is no readable image gives no preview either, never an exception. */
    @Test
    fun aFileThatIsNoReadableImageGivesNoPreview() {
        val text = Files.writeString(directory.resolve("notiz.png"), "kein Bild").toString()
        val broken = Files.write(directory.resolve("kaputt.png"), Files.readAllBytes(Path.of(image("ganz.png", "png", 50, 50))).copyOf(40)).toString()

        assertEquals(listOf(null, null), listOf(text, broken).map { previews.preview(it, 192, 108) })
    }
}
