package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.keys.AccessibilityAudit
import javafx.scene.Parent
import javafx.scene.Scene

/** AC3 test 3: on the JavaFX thread, the gaps a screen reader would meet in [root] (no name, no label, a tooltip that is not help). */
internal fun accessibilityGaps(root: Parent): List<String> {
    // AC4 test 4: in the light palette also no weak contrast and no small button.
    Scene(root, 1024.0, 720.0).stylesheets += ink.stroh.stfuok.keys.Palettes.LIGHT
    root.applyCss()
    root.layout()
    return AccessibilityAudit.audit(root)
        .filter { it.kind != AccessibilityAudit.Kind.CUT_TEXT }
        .map { "${it.kind} ${it.node} ${it.detail}" }
}
