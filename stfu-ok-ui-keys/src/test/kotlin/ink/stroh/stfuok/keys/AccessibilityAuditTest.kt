package ink.stroh.stfuok.keys

import javafx.fxml.FXMLLoader
import javafx.scene.Parent
import javafx.scene.Scene
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC2, AC3, AC4: the audit finds a control without a spoken name, a tooltip that is not the control's help, text under
 * its contrast, a field's border, a check box's box or a focus ring under 3:1, a cut text, a button under 24 x 24 pixels;
 * an image marked decorative needs no name; a list or table without a name of its own (DEC Q396 a).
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
        val findings = FxThread.run {
            val root = sample()
            // AC4: the focused field's ring is checked too; a control shows its focus only in a window that has it.
            val stage = javafx.stage.Stage().apply { scene = root.scene }
            stage.show()
            root.lookup("#paleFocus").requestFocus()
            root.applyCss()
            root.layout()
            AccessibilityAudit.audit(root).map { "${it.kind} ${it.node}" }.also { stage.hide() }
        }

        assertEquals(
            listOf(
                "NO_NAME symbol", "NO_NAME letter", "NO_NAME picture", "NO_NAME nameless", "NO_LABEL unlabelled", "NO_HELP tipped", "LOW_CONTRAST pale",
                "LOW_UI_CONTRAST paleBorder", "LOW_UI_CONTRAST paleBox", "LOW_UI_CONTRAST paleFocus", "CUT_TEXT cramped", "SMALL_TARGET tiny",
            ),
            findings,
        )
    }
}
