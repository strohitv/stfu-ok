package ink.stroh.stfuok.adapter.desktop

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage

/**
 * The real [Tray]: java.awt.SystemTray with one TrayIcon (DEC E1, E3); no menu, no click action. Windows shows the
 * message as a system notification, macOS in the Notification Center (since JDK 10). Checked by hand (README).
 */
class AwtTray : Tray {
    private var icon: TrayIcon? = null

    override fun addIcon(tooltip: String) {
        val trayIcon = TrayIcon(icon(), tooltip).apply { isImageAutoSize = true }
        SystemTray.getSystemTray().add(trayIcon)
        icon = trayIcon
    }

    override fun display(title: String, text: String) {
        checkNotNull(icon) { "no tray icon" }.displayMessage(title, text, TrayIcon.MessageType.INFO)
    }

    companion object {
        private const val SIZE = 16

        /** DEC E3: a dark red square with a white "S", until packaging brings the app icon. */
        fun icon(): BufferedImage = BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB).also { image ->
            val graphics = image.createGraphics()
            try {
                graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
                graphics.color = Color(0xB0, 0x20, 0x20)
                graphics.fillRect(0, 0, SIZE, SIZE)
                graphics.color = Color.WHITE
                graphics.font = Font(Font.SANS_SERIF, Font.BOLD, 13)
                val metrics = graphics.fontMetrics
                graphics.drawString("S", (SIZE - metrics.stringWidth("S")) / 2, (SIZE - metrics.height) / 2 + metrics.ascent)
            } finally {
                graphics.dispose()
            }
        }
    }
}
