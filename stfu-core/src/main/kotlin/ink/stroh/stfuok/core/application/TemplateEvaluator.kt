package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.ScriptConstants
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateText
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.ScriptSession

/** Turns a template into the details of one video (ADD 1, analysis/06 1.1, DEC Q33c). */
class TemplateEvaluator(
    private val scripts: ScriptPort,
    private val rules: PathRules,
    private val log: System.Logger = System.getLogger(TemplateEvaluator::class.java.name),
) {
    fun evaluate(template: Template, videoFile: String): EvaluatedVideo {
        val constants = ScriptConstants.of(videoFile, template.name, rules)
        val session = scripts.open(ScriptContext(constants, emptyList()))
        if (template.preparationScript.isNotBlank()) session.run(template.preparationScript)
        val planned = template.plannedVideoFor(constants.getValue("filename"), constants.getValue("filenameext"))
        fun text(field: String) = TemplateText.evaluate(field, { planned?.field(it) ?: "" }) { code -> (session.run(code) as? ScriptOutcome.Value)?.text ?: "" }
        val details = VideoDetails(
            title = text(template.title).take(TITLE_LIMIT),
            description = text(template.description).take(DESCRIPTION_LIMIT),
            thumbnail = text(template.thumbnailPath),
            tags = text(template.tags).take(TAGS_LIMIT).split(',').map { it.trim() }.filter { it.isNotEmpty() },
            category = template.categoryId.toString(),
            language = template.defaultLanguage,
            license = template.license,
            privacy = template.privacy,
            embeddable = template.embeddable,
            publicStats = template.publicStatsViewable,
            playlistId = template.playlistId.takeIf { template.addToPlaylist },
        )
        return EvaluatedVideo(details, session)
    }

    private companion object {
        /** The limits of the old app (analysis/06 1.1). */
        const val TITLE_LIMIT = 100
        const val DESCRIPTION_LIMIT = 5000
        const val TAGS_LIMIT = 500
    }
}

/** The details of a video and the script session that the cleanup script continues (DEC Q39e). */
class EvaluatedVideo(val details: VideoDetails, val session: ScriptSession)
