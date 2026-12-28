package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.ScriptConstants
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TemplateEvaluatorTest {

    private val scripts = FakeScriptPort()
    private val log = RecordingLogger()
    private val evaluator = TemplateEvaluator(scripts, PathRules.LINUX, log)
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

    /** analysis/06 1.3, 1.4: placeholders come from the planned video of the file; scripts get the constants. */
    @Test
    fun placeholdersComeFromThePlannedVideoAndScriptsGetTheConstants() {
        val planned = template.copy(title = "Folge <episode>", plannedVideos = listOf(PlannedVideo("a.mp4", mapOf("Episode" to "12"))))

        val title = evaluator.evaluate(planned, "/videos/a.mp4").details.title

        assertEquals("Folge 12", title)
        assertEquals(ScriptConstants.of("/videos/a.mp4", "LP", PathRules.LINUX), scripts.sessions.single().context.constants)
    }

    /** analysis/06 1.1: the old limits, title 100, description 5000 characters. */
    @Test
    fun titleAndDescriptionAreCutToTheirLimits() {
        val long = template.copy(title = "t".repeat(101), description = "d".repeat(5001))

        val details = evaluator.evaluate(long, "/videos/a.mp4").details

        assertEquals(listOf(100, 5000), listOf(details.title.length, details.description.length))
    }

    /** analysis/06 1.1, DEC Q39b: the tag text is cut to 500, split at ",", each tag trimmed, empty ones dropped. */
    @Test
    fun theTagTextIsCutThenSplitIntoTrimmedTags() {
        val tagged = template.copy(tags = " Let's Play , ,Gaming," + "x".repeat(500))

        val tags = evaluator.evaluate(tagged, "/videos/a.mp4").details.tags

        assertEquals(listOf("Let's Play", "Gaming", "x".repeat(500 - 22)), tags)
    }

    /** analysis/06 1.1: the settings that are not evaluated are copied; the playlist only when it is switched on. */
    @Test
    fun thePlainSettingsAreCopiedAndThePlaylistOnlyWhenSwitchedOn() {
        val settings = template.copy(
            categoryId = 22, defaultLanguage = "en", license = License.CREATIVE_COMMONS, privacy = Privacy.UNLISTED,
            embeddable = false, publicStatsViewable = true, playlistId = "PL1",
        )

        val off = evaluator.evaluate(settings, "/videos/a.mp4").details
        val on = evaluator.evaluate(settings.copy(addToPlaylist = true), "/videos/a.mp4").details

        assertEquals(
            VideoDetails(category = "22", language = "en", license = License.CREATIVE_COMMONS, privacy = Privacy.UNLISTED, embeddable = false, publicStats = true, thumbnail = ""),
            off,
        )
        assertEquals(listOf(null, "PL1"), listOf(off.playlistId, on.playlistId))
    }

    /** PS8 item 10 (DEC Q288, Q321): the entry takes the template's route of its playlist. */
    @Test
    fun theEntryTakesTheTemplatesPlaylistRoute() {
        val direct = template.copy(addToPlaylist = true, playlistId = "PL1")

        val viaService = evaluator.evaluate(direct.copy(playlistViaService = true), "/videos/a.mp4").details

        assertEquals(false to true, evaluator.evaluate(direct, "/videos/a.mp4").details.playlistViaService to viaService.playlistViaService)
        assertEquals("PL1", viaService.playlistId)
    }

    /** DEC QL14: a compile error, runtime error or timeout empties only its own block; the rest goes on. */
    @Test
    fun aFailingBlockGivesAnEmptyResultAndTheRestGoesOn() {
        scripts.outcomes["bad"] = ScriptOutcome.CompileError("unresolved reference")
        scripts.outcomes["boom"] = ScriptOutcome.RuntimeError("division by zero")
        scripts.outcomes["slow"] = ScriptOutcome.TimedOut
        val failing = template.copy(title = "A <<<bad>>> B <<<fine>>>", description = "<<<boom>>>.", tags = "x, <<<slow>>>")

        val details = evaluator.evaluate(failing, "/videos/a.mp4").details

        assertEquals(listOf("A  B fine!", ".", "x"), listOf(details.title, details.description, details.tags.joinToString()))
    }

    /** DEC QL14, Q39c: one entry per problem with template, field, block number and reason, never the code. */
    @Test
    fun eachProblemWritesOneLogEntryThatExplainsIt() {
        scripts.outcomes["secretCode()"] = ScriptOutcome.CompileError("unresolved reference")
        scripts.outcomes["boom"] = ScriptOutcome.RuntimeError("division by zero")
        scripts.outcomes["slow"] = ScriptOutcome.TimedOut
        val failing = template.copy(title = "<<<fine>>> <<<secretCode()>>>", description = "<<<boom>>>", tags = "<<<slow>>>")

        evaluator.evaluate(failing, "/videos/a.mp4")

        assertEquals(
            listOf(
                "WARNING Template LP, title, block 2: compile error: unresolved reference",
                "WARNING Template LP, description, block 1: runtime error: division by zero",
                "WARNING Template LP, tags, block 1: timeout",
            ),
            log.entries,
        )
    }

    /** SC13, DEC QL14: a failing preparation script is logged; the fields still run on the same session. */
    @Test
    fun aFailingPreparationScriptIsLoggedAndTheFieldsStillRun() {
        scripts.outcomes["prepare"] = ScriptOutcome.RuntimeError("file not found")

        val title = evaluator.evaluate(template.copy(preparationScript = "prepare", title = "<<<filename>>>"), "/videos/a.mp4").details.title

        assertEquals("filename!", title)
        assertEquals(listOf("WARNING Template LP, preparation script: runtime error: file not found"), log.entries)
        assertEquals(listOf("prepare", "filename"), scripts.sessions.single().ran)
    }

    /** DEC QL14: even an engine that throws never stops the evaluation; it counts as a runtime error. */
    @Test
    fun anEngineThatThrowsCountsAsARuntimeError() {
        scripts.throwing["broken"] = IllegalStateException("engine crashed")

        val title = evaluator.evaluate(template.copy(title = "a<<<broken>>>b"), "/videos/a.mp4").details.title

        assertEquals("ab", title)
        assertEquals(listOf("WARNING Template LP, title, block 1: runtime error: engine crashed"), log.entries)
    }

    /** analysis/06 1.6, DEC Q39d: one entry per line, empty and // lines ignored, the global list first. */
    @Test
    fun theSessionGetsTheGlobalAndThenTheTemplateExtraJars() {
        val withJars = TemplateEvaluator(scripts, PathRules.LINUX, log, globalExtraJars = "/libs/global.jar\r\n// comment\n\n")

        withJars.evaluate(template.copy(extraJars = "  /libs/template.jar \n//old.jar"), "/videos/a.mp4")

        assertEquals(listOf("/libs/global.jar", "/libs/template.jar"), scripts.sessions.single().context.extraJars)
    }

    /**
     * CS3 P8: with the requirements met, a flagged template's preparation script, blocks and cleanup script run on a C#
     * session for the saved folder; it gets the constants and only the template's own list; problems as for Kotlin.
     */
    @Test
    fun aLegacyCSharpTemplateRunsOnTheCSharpSessionWhenTheRequirementsAreMet() {
        val legacySettings = InMemoryLegacyCSharpSettingsRepository().apply { save(ink.stroh.stfuok.core.domain.LegacyCSharpSettings("""C:\stfu""")) }
        val csharp = FakeLegacyCSharpRuntime()
        csharp.scripts.outcomes["broken"] = ScriptOutcome.CompileError("CS0103")
        val withCSharp = TemplateEvaluator(
            scripts, PathRules.LINUX, log, globalExtraJars = "/libs/global.jar",
            legacyCSharp = ink.stroh.stfuok.core.application.LegacyCSharpSupport(legacySettings, csharp),
        )
        val flagged = template.copy(
            legacyCSharp = true, preparationScript = "prepare", title = "T <<<title>>> <<<broken>>>", cleanupScript = "cleanup",
            extraJars = "System.Xml\n// alt",
        )

        val evaluated = withCSharp.evaluate(flagged, "/videos/a.mp4")
        withCSharp.cleanup(flagged, evaluated.session)

        val session = csharp.scripts.sessions.single()
        assertEquals(emptyList(), scripts.sessions)
        assertEquals(listOf("""C:\stfu"""), csharp.opened)
        assertEquals(listOf("prepare", "title", "broken", "cleanup"), session.ran)
        assertEquals(ScriptContext(ScriptConstants.of("/videos/a.mp4", "LP", PathRules.LINUX), listOf("System.Xml")), session.context)
        assertEquals("T title! ", evaluated.details.title)
        assertEquals(listOf("WARNING Template LP, title, block 2: compile error: CS0103"), log.entries)
    }

    /**
     * CS3 P9: with a requirement missing, the template stays usable: no session runs code, every block gives "", the
     * placeholders and the other values are filled, and one warning names the template and the point, without code.
     */
    @Test
    fun aLegacyCSharpTemplateWithAMissingRequirementGivesEmptyBlocksAndOneWarning() {
        val csharp = FakeLegacyCSharpRuntime()
        csharp.answer = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.ROSLYN, "Microsoft.CodeAnalysis.dll")
        val withCSharp = TemplateEvaluator(
            scripts, PathRules.LINUX, log,
            legacyCSharp = ink.stroh.stfuok.core.application.LegacyCSharpSupport(InMemoryLegacyCSharpSettingsRepository(), csharp),
        )
        val flagged = template.copy(
            legacyCSharp = true, preparationScript = "prepare", cleanupScript = "cleanup", title = "Folge <episode>: <<<secret()>>>",
            tags = "lp, <<<tags>>>", privacy = Privacy.PUBLIC, plannedVideos = listOf(PlannedVideo("a.mp4", mapOf("episode" to "12"))),
        )

        val evaluated = withCSharp.evaluate(flagged, "/videos/a.mp4")
        withCSharp.cleanup(flagged, evaluated.session)

        assertEquals(emptyList(), csharp.opened)
        assertEquals(emptyList(), scripts.sessions)
        assertEquals(listOf("Folge 12: ", listOf("lp"), Privacy.PUBLIC), listOf(evaluated.details.title, evaluated.details.tags, evaluated.details.privacy))
        assertEquals(listOf("WARNING Template LP, Legacy C# Support: requirement not met: ROSLYN (Microsoft.CodeAnalysis.dll)"), log.entries)
    }

    /** CS3 P9, DEC QL14: a requirements check that throws counts as not met, with its message, and stops nothing. */
    @Test
    fun aThrowingRequirementsCheckCountsAsNotMet() {
        val csharp = FakeLegacyCSharpRuntime()
        csharp.throwing = IllegalStateException("access denied")
        val withCSharp = TemplateEvaluator(
            scripts, PathRules.LINUX, log,
            legacyCSharp = ink.stroh.stfuok.core.application.LegacyCSharpSupport(InMemoryLegacyCSharpSettingsRepository(), csharp),
        )

        val title = withCSharp.evaluate(template.copy(legacyCSharp = true, title = "a<<<x>>>b"), "/videos/a.mp4").details.title

        assertEquals("ab", title)
        assertEquals(emptyList<String>(), csharp.opened)
        assertEquals(listOf("WARNING Template LP, Legacy C# Support: requirement not met: access denied"), log.entries)
    }

    /** CS3 P9: an evaluator without Legacy C# Support treats a flagged template as not met; its C# code never reaches Kotlin. */
    @Test
    fun withoutLegacyCSharpSupportAFlaggedTemplateCountsAsNotMet() {
        val title = evaluator.evaluate(template.copy(legacyCSharp = true, title = "a<<<x>>>b"), "/videos/a.mp4").details.title

        assertEquals("ab", title)
        assertEquals(emptyList(), scripts.sessions)
        assertEquals(listOf("WARNING Template LP, Legacy C# Support: requirement not met: not available"), log.entries)
    }

    /** CS3 P8: a template without the flag keeps the Kotlin session with both JAR lists, even with Legacy C# Support wired. */
    @Test
    fun aTemplateWithoutTheFlagStaysWithKotlin() {
        val csharp = FakeLegacyCSharpRuntime()
        val withCSharp = TemplateEvaluator(
            scripts, PathRules.LINUX, log, globalExtraJars = "/libs/global.jar",
            legacyCSharp = ink.stroh.stfuok.core.application.LegacyCSharpSupport(InMemoryLegacyCSharpSettingsRepository(), csharp),
        )

        val title = withCSharp.evaluate(template.copy(title = "<<<x>>>", extraJars = "/libs/t.jar"), "/videos/a.mp4").details.title

        assertEquals("x!", title)
        assertEquals(listOf("/libs/global.jar", "/libs/t.jar"), scripts.sessions.single().context.extraJars)
        assertEquals(emptyList<String>() to emptyList<String>(), csharp.checked to csharp.opened)
    }

    /** spec/06 rule 10, DEC Q7: scripts get the constants and the JAR list only; no account, no planned values. */
    @Test
    fun scriptsReceiveOnlyTheDefinedInformation() {
        val planned = template.copy(plannedVideos = listOf(PlannedVideo("a", mapOf("secret" to "s3cr3t"))))

        evaluator.evaluate(planned, "/videos/a.mp4")

        val context = scripts.sessions.single().context
        assertEquals(listOf("constants", "extraJars"), ScriptContext::class.java.declaredFields.map { it.name }.sorted())
        assertEquals(setOf("file", "filename", "fileext", "filenameext", "folder", "foldername", "template"), context.constants.keys)
        assertFalse("s3cr3t" in context.toString() || TestAccounts.A.id.value in context.toString())
    }

    /** analysis/03 1.3, DEC B3: the insert flags and "made for kids" are copied too. */
    @Test
    fun theInsertFlagsAndMadeForKidsAreCopied() {
        val settings = template.copy(notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true)

        val details = evaluator.evaluate(settings, "/videos/a.mp4").details

        assertEquals(listOf(false, true, true, true), listOf(details.notifySubscribers, details.autoLevels, details.stabilize, details.madeForKids))
    }
}
