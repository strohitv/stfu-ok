package ink.stroh.stfuok.tray

import org.freedesktop.dbus.Struct
import org.freedesktop.dbus.annotations.Position
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.nio.ByteBuffer

/** One size of a StatusNotifierItem's icon (D-Bus type (iiay)): ARGB32 pixels in network byte order (DEC Q371). */
class Pixmap(
    @field:Position(0) val width: Int,
    @field:Position(1) val height: Int,
    @field:Position(2) val data: ByteArray,
) : Struct() {
    companion object {
        /** [image] scaled to [size] x [size]. */
        fun of(image: BufferedImage, size: Int): Pixmap {
            val scaled = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
            val graphics = scaled.createGraphics()
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                graphics.drawImage(image, 0, 0, size, size, null)
            } finally {
                graphics.dispose()
            }
            val bytes = ByteBuffer.allocate(size * size * 4) // big-endian, as the specification wants
            scaled.getRGB(0, 0, size, size, null, 0, size).forEach(bytes::putInt)
            return Pixmap(size, size, bytes.array())
        }
    }
}
