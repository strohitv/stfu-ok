package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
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
    /** The global extra-JAR list, one entry per line (DEC QL2, Q39d); stored in a later step. */
    private val globalExtraJars: String = "",
    /** Legacy C# Support (DEC X12, CS3 P8, P9); null where it is not wired. */
    private val legacyCSharp: LegacyCSharpSupport? = null,
) {
    fun evaluate(template: Template, videoFile: String): EvaluatedVideo {
        val constants = ScriptConstants.of(videoFile, template.name, rules)
        val session = if (template.legacyCSharp) {
            legacySession(template, ScriptContext(constants, jarList(template.extraJars)))
        } else {
            scripts.open(ScriptContext(constants, jarList(globalExtraJars) + jarList(template.extraJars)))
        }
        if (template.preparationScript.isNotBlank()) {
            problem(template, "preparation script", safely(session, template.preparationScript))
        }
        val planned = template.plannedVideoFor(constants.getValue("filename"), constants.getValue("filenameext"))
        fun text(name: String, field: String): String {
            var block = 0
            return TemplateText.evaluate(field, { planned?.field(it) ?: "" }) { code ->
                block++
                when (val outcome = safely(session, code)) {
                    is ScriptOutcome.Value -> outcome.text
                    else -> "".also { problem(template, "$name, block $block", outcome) }
                }
            }
        }
        val details = VideoDetails(
            title = text("title", template.title).take(TITLE_LIMIT),
            description = text("description", template.description).take(DESCRIPTION_LIMIT),
            thumbnail = text("thumbnail", template.thumbnailPath),
            tags = text("tags", template.tags).take(TAGS_LIMIT).split(',').map { it.trim() }.filter { it.isNotEmpty() },
            category = template.categoryId.toString(),
            language = template.defaultLanguage,
            license = template.license,
            privacy = template.privacy,
            embeddable = template.embeddable,
            publicStats = template.publicStatsViewable,
            playlistId = template.playlistId.takeIf { template.addToPlaylist },
            playlistViaService = template.playlistViaService,
            notifySubscribers = template.notifySubscribers,
            autoLevels = template.autoLevels,
            stabilize = template.stabilize,
            madeForKids = template.madeForKids,
        )
        return EvaluatedVideo(details, session)
    }

    /** Runs the cleanup script of [template] on [session] (ADD 1, SC13); a problem is only logged (DEC QL14). */
    fun cleanup(template: Template, session: ScriptSession) {
        if (template.cleanupScript.isNotBlank()) problem(template, "cleanup script", safely(session, template.cleanupScript))
    }

    /**
     * CS3 P8, P9: a C# session when the requirements are met; otherwise one warning and a session that runs nothing,
     * so every block gives "" and the template stays usable.
     */
    private fun legacySession(template: Template, context: ScriptContext): ScriptSession {
        val support = legacyCSharp
        val missing = try {
            when (val check = support?.check()) {
                null -> "not available"
                is LegacyCSharpCheck.Met -> null
                is LegacyCSharpCheck.Missing -> "${check.requirement} (${check.detail})"
            }
        } catch (e: RuntimeException) {
            e.message ?: e.javaClass.simpleName
        }
        if (support != null && missing == null) return support.open(context)
        log.log(System.Logger.Level.WARNING, "Template {0}, Legacy C# Support: requirement not met: {1}", template.name, missing)
        return NothingRuns
    }

    /** CS3 P9: the session of a template whose requirements are missing; nothing runs, every result is "". */
    private object NothingRuns : ScriptSession {
        override fun run(code: String): ScriptOutcome = ScriptOutcome.Value("")

        override fun close() = Unit
    }

    /** One entry per line; empty lines and lines starting with // are ignored (analysis/06 1.6). */
    private fun jarList(text: String): List<String> =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("//") }

    /** An adapter that throws counts as a runtime error, so it never stops a scan or an enqueue (DEC QL14). */
    private fun safely(session: ScriptSession, code: String): ScriptOutcome =
        try {
            session.run(code)
        } catch (e: RuntimeException) {
            ScriptOutcome.RuntimeError(e.message ?: e.javaClass.simpleName)
        }

    /** One entry that explains the problem, never with the code or results (DEC QL14, Q39c). */
    private fun problem(template: Template, where: String, outcome: ScriptOutcome) {
        val reason = when (outcome) {
            is ScriptOutcome.CompileError -> "compile error: ${outcome.reason}"
            is ScriptOutcome.RuntimeError -> "runtime error: ${outcome.reason}"
            is ScriptOutcome.TimedOut -> "timeout"
            is ScriptOutcome.Value -> return
        }
        log.log(System.Logger.Level.WARNING, "Template {0}, {1}: {2}", template.name, where, reason)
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
