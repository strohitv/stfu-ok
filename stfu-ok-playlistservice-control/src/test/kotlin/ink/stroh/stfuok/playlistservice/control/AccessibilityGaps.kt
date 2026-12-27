package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.keys.AccessibilityAudit
import javafx.scene.Parent
import javafx.scene.Scene

/** AC3 test 3: on the JavaFX thread, the gaps a screen reader would meet in [root] (no name, no label, a tooltip that is not help). */
internal fun accessibilityGaps(root: Parent): List<String> {
    // AC4 tests 4, 8: in the light palette also no weak contrast and no small button, and at 200 % on a 1280 x 1024
    // screen (640 x 512, the content scrolling as in the app) no cut text.
    val window = ink.stroh.stfuok.keys.Reflow.wrap(root)
    Scene(window, 640.0, 512.0).stylesheets += ink.stroh.stfuok.keys.Palettes.LIGHT
    window.applyCss()
    window.layout()
    return AccessibilityAudit.audit(window)
        .map { "${it.kind} ${it.node} ${it.detail}" }
}
