package ink.stroh.stfuok.adapter.ui.host

import javafx.geometry.Rectangle2D

/**
 * The bounds of the main window when it is not maximized (DEC R1, AC2c P2): [width] x [height], each limited to the
 * [usable] screen area, centered on it.
 */
internal fun initialBounds(width: Double, height: Double, usable: Rectangle2D): Rectangle2D {
    val w = minOf(width, usable.width)
    val h = minOf(height, usable.height)
    return Rectangle2D(usable.minX + (usable.width - w) / 2, usable.minY + (usable.height - h) / 2, w, h)
}
