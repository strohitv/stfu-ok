package ink.stroh.stfuok.playlistservice.control

/** The program's window as the logic sees it (the Swing frame with JavaFX content is the real one, DEC fixed UI). */
interface WindowHost {
    fun show()

    fun toFront()

    fun hide()
}
