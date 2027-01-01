package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** SC2, DEC Q105: the running app makes thumbnail previews with the image adapter, for the views and mails. */
class ThumbnailPreviewIT {

    @TempDir
    lateinit var directory: Path

    @Test
    fun theContextMakesThumbnailPreviews() {
        val file = directory.resolve("bild.png").also { ImageIO.write(BufferedImage(32, 18, BufferedImage.TYPE_INT_RGB), "png", it.toFile()) }

        val preview = SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")
            .use { context -> context.getBean(ThumbnailPreviewPort::class.java).preview(file.toString(), 192, 108) }

        val image = ImageIO.read(ByteArrayInputStream(assertNotNull(preview)))
        assertEquals(192 to 108, image.width to image.height)
    }
}
