package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.TemplateService
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveTemplate
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UpdateTemplateScripts
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** The template use cases of F5 (DEC Q160, Q167-Q180). */
class TemplateServiceTest {
    private val caller = CallerContext.LOCAL_DESKTOP
    private val accountA = TestAccounts.A.id
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val repository = InMemoryTemplateRepository()
    private val settings = InMemoryTemplateSettingsRepository()
    private val service = TemplateService(repository, settings, events, clock)
    private val received = mutableListOf<Event>().also { list -> events.subscribe(caller) { list += it } }

    private fun announced() = received.map { "${it.type} ${it.entityId} ${it.data["name"]}" }

    @Test
    fun listGivesIdAndNameOfTheAccountsTemplatesInOrder() {
        val templates = InMemoryTemplateRepository(
            Template(TemplateId(2), accountA, name = "Let's Play"),
            Template(TemplateId(1), accountA, name = "Vlog"),
            Template(TemplateId(3), TestAccounts.B.id, name = "Other"),
        )

        val listed = TemplateService(templates, settings, events, clock).list(caller, accountA).orFail()

        // DEC Q167: the account's order is the stored order (here the order of storing), not the id order.
        assertEquals(listOf(TemplateSummary(TemplateId(2), "Let's Play"), TemplateSummary(TemplateId(1), "Vlog")), listed)
        assertEquals(emptyList(), service.list(caller, accountA).orFail())
    }

    /** DEC Q167, B3, P3: a new template has the defaults and the stored "made for kids" default; it is announced. */
    @Test
    fun createStoresANewTemplateWithTheDefaults() {
        settings.save(TemplateSettings(madeForKidsDefault = true))

        val created = service.create(caller, CreateTemplate(accountA, "Let's Play")).orFail()

        assertEquals(Template(created.id, accountA, name = "Let's Play", madeForKids = true), created)
        assertEquals(created, service.template(caller, created.id).orFail())
        assertEquals(listOf("TEMPLATE_ADDED template:${created.id.value} Let's Play"), announced())
    }

    /** DEC Q178: template(id) also reads a template in the recycle bin; an unknown id is not found. */
    @Test
    fun templateReadsEveryValueAlsoInTheBinButNotAnUnknownOne() {
        val stored = repository.add(Template(TemplateId(0), accountA, name = "weg", title = "t"))
        repository.saveRemovedAt(stored.id, clock.instant())

        assertEquals(stored.copy(removedAt = clock.instant()), service.template(caller, stored.id).orFail())
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("99"))), service.template(caller, TemplateId(99)))
    }

    /** DEC Q167: update changes every value except scripts, extra JARs, the next upload suggestion, the account and the bin mark. */
    @Test
    fun updateChangesEveryValueButTheScriptsAndTheSuggestion() {
        val stored = repository.add(
            Template(
                TemplateId(0), accountA, name = "alt", preparationScript = "p()", cleanupScript = "c()", extraJars = "/a.jar",
                nextUploadSuggestion = java.time.LocalDateTime.parse("2026-12-20T18:00"),
            ),
        )
        val wanted = stored.copy(
            accountId = TestAccounts.B.id, name = "neu", title = "Titel <nummer>", madeForKids = true, expertMode = true,
            preparationScript = "anders()", cleanupScript = "", extraJars = "", nextUploadSuggestion = null, removedAt = clock.instant(),
        )

        val updated = service.update(caller, wanted).orFail()

        assertEquals(stored.copy(name = "neu", title = "Titel <nummer>", madeForKids = true, expertMode = true), updated)
        assertEquals(updated, repository.find(stored.id))
        assertEquals(listOf("TEMPLATE_CHANGED template:${stored.id.value} neu"), announced())
    }

    /** DEC Q182: "Veröffentlichungsdatum nächstes Video" is set or cleared on its own and announced. */
    @Test
    fun setNextUploadSuggestionSetsOrClearsOnlyTheSuggestion() {
        val stored = repository.add(Template(TemplateId(0), accountA, name = "lp", title = "t"))
        val suggestion = java.time.LocalDateTime.parse("2026-12-20T18:00")

        val set = service.setNextUploadSuggestion(caller, stored.id, suggestion).orFail()
        val cleared = service.setNextUploadSuggestion(caller, stored.id, null).orFail()

        assertEquals(stored.copy(nextUploadSuggestion = suggestion), set)
        assertEquals(stored, cleared)
        assertEquals(stored, repository.find(stored.id))
        assertEquals(List(2) { "TEMPLATE_CHANGED template:${stored.id.value} lp" }, announced())
    }

    /** DEC Q182, Q178: the suggestion of a template in the recycle bin or of an unknown one cannot be set. */
    @Test
    fun setNextUploadSuggestionRefusesATemplateInTheBinOrAnUnknownOne() {
        val binned = repository.add(Template(TemplateId(0), accountA, name = "weg"))
        repository.saveRemovedAt(binned.id, clock.instant())
        val suggestion = java.time.LocalDateTime.parse("2026-12-20T18:00")

        assertEquals(
            listOf(listOf("${binned.id.value}"), listOf("99")).map { UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, it)) },
            listOf(service.setNextUploadSuggestion(caller, binned.id, suggestion), service.setNextUploadSuggestion(caller, TemplateId(99), suggestion)),
        )
        assertEquals(null, repository.find(binned.id)?.nextUploadSuggestion)
        assertEquals(emptyList(), announced())
    }

    /** DEC Q178: a template in the recycle bin or an unknown one cannot be changed. */
    @Test
    fun updateRefusesATemplateInTheBinOrAnUnknownOne() {
        val binned = repository.add(Template(TemplateId(0), accountA, name = "weg"))
        repository.saveRemovedAt(binned.id, clock.instant())

        assertEquals(
            listOf(listOf("${binned.id.value}"), listOf("99")).map { UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, it)) },
            listOf(service.update(caller, binned.copy(name = "x")), service.update(caller, Template(TemplateId(99), accountA))),
        )
        assertEquals("weg", repository.find(binned.id)?.name)
    }

    /** DEC Q169: like the old check, an unclosed placeholder or code block refuses saving and names the fields. */
    @Test
    fun updateRefusesMalformedPlaceholdersAndNamesTheFields() {
        val stored = repository.add(Template(TemplateId(0), accountA, name = "alt"))

        val refused = service.update(caller, stored.copy(title = "Teil <nummer", tags = "a, <<<b", description = "ok <x>"))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.INVALID_TEMPLATE, listOf("title", "tags"))), refused)
        assertEquals(stored, repository.find(stored.id))
        assertEquals(emptyList(), announced())
    }

    /** DEC Q167: scripts and extra JARs change only through updateScripts, which needs EDIT_SCRIPTS; the bin refuses it. */
    @Test
    fun updateScriptsChangesOnlyTheScriptsAndNeedsTheScriptPermission() {
        val stored = repository.add(Template(TemplateId(0), accountA, name = "lp", title = "t"))
        val binned = repository.add(Template(TemplateId(0), accountA, name = "weg"))
        repository.saveRemovedAt(binned.id, clock.instant())
        val port = ink.stroh.stfuok.core.application.PermissionEnforcement.protect(ink.stroh.stfuok.core.port.inbound.TemplatePort::class.java, service)
        val configurer = CallerContext(
            ink.stroh.stfuok.core.port.inbound.CallerKind.WEB_CLIENT,
            setOf(ink.stroh.stfuok.core.port.inbound.Permission.READ, ink.stroh.stfuok.core.port.inbound.Permission.CHANGE_CONFIGURATION),
        )

        val updated = port.updateScripts(caller, UpdateTemplateScripts(stored.id, "prepare()", "cleanup()", "/jars/a.jar", legacyCSharp = false)).orFail()
        val denied = port.updateScripts(configurer, UpdateTemplateScripts(stored.id, "", "", "", legacyCSharp = false))
        val inBin = port.updateScripts(caller, UpdateTemplateScripts(binned.id, "x()", "", "", legacyCSharp = false))

        assertEquals(stored.copy(preparationScript = "prepare()", cleanupScript = "cleanup()", extraJars = "/jars/a.jar"), updated)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("EDIT_SCRIPTS"))), denied)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("${binned.id.value}"))), inBin)
        assertEquals(updated, repository.find(stored.id))
        assertEquals(listOf("TEMPLATE_CHANGED template:${stored.id.value} lp"), announced())
    }

    /** CS3 P3: the Legacy C# Support flag changes only through updateScripts; update keeps it, duplicate copies it. */
    @Test
    fun theLegacyCSharpFlagChangesOnlyThroughUpdateScripts() {
        val stored = repository.add(Template(TemplateId(0), accountA, name = "alt"))

        val ticked = service.updateScripts(caller, UpdateTemplateScripts(stored.id, "", "", "", legacyCSharp = true)).orFail()
        val updated = service.update(caller, ticked.copy(title = "neu", legacyCSharp = false)).orFail()
        val copy = service.duplicate(caller, stored.id).orFail()
        val cleared = service.updateScripts(caller, UpdateTemplateScripts(stored.id, "", "", "", legacyCSharp = false)).orFail()

        assertEquals(false, stored.legacyCSharp)
        assertEquals(true, ticked.legacyCSharp)
        assertEquals(true, updated.legacyCSharp)
        assertEquals(true, copy.legacyCSharp)
        assertEquals(false, cleared.legacyCSharp)
        assertEquals(false, repository.find(stored.id)?.legacyCSharp)
    }

    /** DEC Q167: "⁂" copies every value and the planned videos as "<name> (Kopie)" at the end, without the next upload suggestion. */
    @Test
    fun duplicateCopiesEveryValueWithoutTheSuggestion() {
        val stored = repository.add(
            Template(
                TemplateId(0), accountA, name = "Let's Play", title = "<titel>", preparationScript = "p()",
                plannedVideos = listOf(ink.stroh.stfuok.core.domain.PlannedVideo("Teil 1", mapOf("titel" to "Start"))),
                nextUploadSuggestion = java.time.LocalDateTime.parse("2026-12-20T18:00"),
            ),
        )
        val other = repository.add(Template(TemplateId(0), accountA, name = "andere"))

        val copy = service.duplicate(caller, stored.id).orFail()

        assertEquals(stored.copy(id = copy.id, name = "Let's Play (Kopie)", nextUploadSuggestion = null), copy)
        assertEquals(listOf(stored.id, other.id, copy.id), repository.findByAccount(accountA).map { it.id })
        assertEquals(listOf("TEMPLATE_ADDED template:${copy.id.value} Let's Play (Kopie)"), announced())
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("99"))), service.duplicate(caller, TemplateId(99)))
    }

    /** DEC Q167, Q178: a template changes places with its active neighbour of the same account; the ends refuse; the bin is skipped. */
    @Test
    fun moveSwapsWithTheActiveNeighbourOfTheSameAccount() {
        val first = repository.add(Template(TemplateId(0), accountA, name = "eins"))
        val binned = repository.add(Template(TemplateId(0), accountA, name = "weg"))
        repository.add(Template(TemplateId(0), TestAccounts.B.id, name = "b"))
        val second = repository.add(Template(TemplateId(0), accountA, name = "zwei"))
        repository.saveRemovedAt(binned.id, clock.instant())

        service.move(caller, MoveTemplate(second.id, MoveDirection.UP)).orFail()

        assertEquals(listOf("zwei", "eins"), service.list(caller, accountA).orFail().map { it.name })
        assertEquals(setOf("TEMPLATE_CHANGED template:${first.id.value} eins", "TEMPLATE_CHANGED template:${second.id.value} zwei"), announced().toSet())
        assertEquals(
            listOf(ErrorCode.TEMPLATE_AT_START, ErrorCode.TEMPLATE_AT_END, ErrorCode.TEMPLATE_NOT_FOUND),
            listOf(
                service.move(caller, MoveTemplate(second.id, MoveDirection.UP)),
                service.move(caller, MoveTemplate(first.id, MoveDirection.DOWN)),
                service.move(caller, MoveTemplate(binned.id, MoveDirection.DOWN)),
            ).map { (it as UseCaseResult.Failure).error.code },
        )
    }

    /** DEC Q168, Q178, Q179: "-" moves one template to the recycle bin with the time, "x" all of the account's; both announce it. */
    @Test
    fun removeMovesTemplatesToTheRecycleBin() {
        val first = repository.add(Template(TemplateId(0), accountA, name = "eins"))
        val second = repository.add(Template(TemplateId(0), accountA, name = "zwei"))
        val third = repository.add(Template(TemplateId(0), accountA, name = "drei"))
        val ofB = repository.add(Template(TemplateId(0), TestAccounts.B.id, name = "b"))

        service.remove(caller, second.id).orFail()
        val afterOne = service.list(caller, accountA).orFail().map { it.name }
        assertEquals(2, service.removeAll(caller, accountA).orFail())

        assertEquals(listOf("eins", "drei"), afterOne)
        assertEquals(listOf(clock.instant(), clock.instant(), clock.instant(), null), listOf(first, second, third, ofB).map { repository.find(it.id)?.removedAt })
        assertEquals(
            listOf("TEMPLATE_REMOVED template:${second.id.value} zwei", "TEMPLATE_REMOVED template:${first.id.value} eins", "TEMPLATE_REMOVED template:${third.id.value} drei"),
            announced(),
        )
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("${second.id.value}"))), service.remove(caller, second.id))
    }

    /** DEC Q167, Q182: changing templates needs CHANGE_CONFIGURATION; a reading caller is refused and nothing changes. */
    @Test
    fun aReadingCallerCannotChangeTemplates() {
        val stored = repository.add(Template(TemplateId(0), accountA, name = "lp"))
        val port = ink.stroh.stfuok.core.application.PermissionEnforcement.protect(ink.stroh.stfuok.core.port.inbound.TemplatePort::class.java, service)
        val reader = CallerContext(ink.stroh.stfuok.core.port.inbound.CallerKind.WEB_CLIENT, setOf(ink.stroh.stfuok.core.port.inbound.Permission.READ))

        val results = listOf(
            port.create(reader, CreateTemplate(accountA, "neu")),
            port.update(reader, stored.copy(name = "x")),
            port.setNextUploadSuggestion(reader, stored.id, java.time.LocalDateTime.parse("2026-12-20T18:00")),
            port.duplicate(reader, stored.id),
            port.move(reader, MoveTemplate(stored.id, MoveDirection.UP)),
            port.remove(reader, stored.id),
            port.removeAll(reader, accountA),
        )

        assertEquals(List(7) { UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))) }, results)
        assertEquals(listOf(TemplateSummary(stored.id, "lp")), port.list(reader, accountA).orFail())
    }
}
