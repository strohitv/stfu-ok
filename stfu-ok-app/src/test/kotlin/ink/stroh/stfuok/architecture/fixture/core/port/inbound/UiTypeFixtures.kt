package ink.stroh.stfuok.architecture.fixture.core.port.inbound

import java.awt.Color
import javax.swing.JPanel

/** Fixture: an inbound port that returns a Swing type. */
interface SwingPort {
    fun panel(): JPanel
}

/** Fixture: a transfer type that carries an AWT type. */
data class AwtView(val color: Color)
