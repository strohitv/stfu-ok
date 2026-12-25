package ink.stroh.stfuok.playlistservice.control

import java.awt.EventQueue
import javax.swing.JFrame

/** The program's window: a Swing frame with the JavaFX content (the fixed UI decision). */
class SwingWindowHost(private val frame: JFrame) : WindowHost {
    override fun show() = EventQueue.invokeLater {
        frame.extendedState = frame.extendedState and JFrame.ICONIFIED.inv()
        frame.isVisible = true
    }

    override fun toFront() = EventQueue.invokeLater { frame.toFront() }

    override fun hide() = EventQueue.invokeLater { frame.isVisible = false }
}
