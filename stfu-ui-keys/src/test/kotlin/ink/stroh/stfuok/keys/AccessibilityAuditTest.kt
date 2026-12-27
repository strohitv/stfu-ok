package ink.stroh.stfuok.keys

import javafx.fxml.FXMLLoader
import javafx.scene.Parent
import javafx.scene.Scene
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC2, AC3: the audit finds a control without a spoken name, a tooltip that is not the control's help, text under its
 * contrast, a button under 24 x 24 pixels; an image marked decorative needs no name.
 */
class AccessibilityAuditTest {
    /** On the JavaFX thread. */
    private fun sample(): Parent {
        val root: Parent = FXMLLoader(AccessibilityAuditTest::class.java.getResource("/test-ui/a11y-sample.fxml")).load()
        Scene(root, 300.0, 400.0)
        root.applyCss()
        root.layout()
        return root
    }

    @Test
    fun theAuditFindsEachKindOfGapAndNothingElse() {
        val findings = FxThread.run { AccessibilityAudit.audit(sample()).map { "${it.kind} ${it.node}" } }

        assertEquals(
            listOf("NO_NAME symbol", "NO_NAME picture", "NO_LABEL unlabelled", "NO_HELP tipped", "LOW_CONTRAST pale", "SMALL_TARGET tiny"),
            findings,
        )
    }
}
