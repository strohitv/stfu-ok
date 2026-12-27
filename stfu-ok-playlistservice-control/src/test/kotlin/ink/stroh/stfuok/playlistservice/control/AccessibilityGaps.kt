package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.keys.AccessibilityAudit
import javafx.scene.Parent
import javafx.scene.Scene

/** AC3 test 3: on the JavaFX thread, the gaps a screen reader would meet in [root] (no name, no label, a tooltip that is not help). */
internal fun accessibilityGaps(root: Parent): List<String> {
    Scene(root, 1024.0, 720.0)
    root.applyCss()
    root.layout()
    return AccessibilityAudit.audit(root)
        .filter { it.kind in setOf(AccessibilityAudit.Kind.NO_NAME, AccessibilityAudit.Kind.NO_LABEL, AccessibilityAudit.Kind.NO_HELP) }
        .map { "${it.kind} ${it.node} ${it.detail}" }
}
