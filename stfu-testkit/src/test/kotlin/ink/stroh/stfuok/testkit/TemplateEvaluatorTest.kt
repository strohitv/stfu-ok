package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateEvaluatorTest {

    private val scripts = FakeScriptPort()
    private val evaluator = TemplateEvaluator(scripts, PathRules.LINUX)
    private val template = Template(TemplateId(1), TestAccounts.A.id, name = "LP")

    /** analysis/06 1.1: preparation, title, description, thumbnail, tags, all on one session (SC13). */
    @Test
    fun thePreparationAndTheFieldsRunInOrderOnOneSession() {
        val withScripts = template.copy(
            preparationScript = "prepare",
            title = "T <<<title>>>",
            description = "D <<<description>>>",
            thumbnailPath = "<<<thumbnail>>>",
            tags = "<<<tags>>>",
        )

        val details = evaluator.evaluate(withScripts, "/videos/a.mp4").details

        assertEquals(listOf("prepare", "title", "description", "thumbnail", "tags"), scripts.sessions.single().ran)
        assertEquals(listOf("T title!", "D description!", "thumbnail!"), listOf(details.title, details.description, details.thumbnail))
    }
}
