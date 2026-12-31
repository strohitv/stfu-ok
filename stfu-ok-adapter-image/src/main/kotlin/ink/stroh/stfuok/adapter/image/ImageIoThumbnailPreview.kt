package ink.stroh.stfuok.adapter.image

import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.imageio.ImageIO
import kotlin.math.roundToInt

/**
 * Thumbnail previews with the JDK's ImageIO and Java2D (SC2, DEC Q105); the old ThumbnailLoader stretched the image
 * to the box, this one keeps its aspect ratio and leaves the rest of the box transparent.
 */
class ImageIoThumbnailPreview : ThumbnailPreviewPort {

    override fun preview(file: String, width: Int, height: Int): ByteArray? {
        val source = File(file)
        if (!source.isFile) return null
        val image = try {
            ImageIO.read(source)
        } catch (_: IOException) {
            null
        } ?: return null
        val scale = minOf(width.toDouble() / image.width, height.toDouble() / image.height)
        val (scaledWidth, scaledHeight) = (image.width * scale).roundToInt() to (image.height * scale).roundToInt()
        val preview = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        preview.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            drawImage(image, (width - scaledWidth) / 2, (height - scaledHeight) / 2, scaledWidth, scaledHeight, null)
            dispose()
        }
        return ByteArrayOutputStream().also { ImageIO.write(preview, "png", it) }.toByteArray()
    }
}
