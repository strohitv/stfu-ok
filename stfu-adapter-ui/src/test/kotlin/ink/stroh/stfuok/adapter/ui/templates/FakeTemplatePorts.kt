package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveTemplate
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UpdateTemplateScripts
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/**
 * A template port on a list (DEC Q167-Q178), recording every call; [refusal] makes every changing call fail; the
 * recycle bin is a set of ids. [inCore] tells where it runs.
 */
class FakeTemplatePort(private val inCore: () -> Boolean = { true }) : TemplatePort {
    val templates = mutableListOf<Template>()
    val binned = mutableSetOf<TemplateId>()
    val calls = mutableListOf<String>()
    var refusal: UseCaseError? = null

    private fun call(name: String) {
        check(inCore()) { "$name outside the core executor" }
        calls += name
    }

    private fun <T> changing(name: String, change: () -> T): UseCaseResult<T> {
        call(name)
        return refusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(change())
    }

    private fun stored(id: TemplateId) = templates.first { it.id == id }

    override fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>> {
        call("list ${accountId.value}")
        return UseCaseResult.Success(templates.filter { it.accountId == accountId && it.id !in binned }.map { TemplateSummary(it.id, it.name) })
    }

    override fun template(caller: CallerContext, id: TemplateId): UseCaseResult<Template> {
        call("template ${id.value}")
        return templates.firstOrNull { it.id == id }?.let { UseCaseResult.Success(it) }
            ?: UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("${id.value}")))
    }

    override fun create(caller: CallerContext, command: CreateTemplate) = changing("create ${command.name}") {
        Template(nextId(), command.accountId, name = command.name).also { templates += it }
    }

    override fun update(caller: CallerContext, template: Template) = changing("update ${template.name}") {
        val old = stored(template.id)
        template.copy(
            preparationScript = old.preparationScript, cleanupScript = old.cleanupScript, extraJars = old.extraJars, legacyCSharp = old.legacyCSharp,
        )
            .also { templates[templates.indexOf(old)] = it }
    }

    override fun updateScripts(caller: CallerContext, command: UpdateTemplateScripts) = changing("updateScripts ${command.id.value}") {
        stored(command.id).copy(
            preparationScript = command.preparationScript, cleanupScript = command.cleanupScript, extraJars = command.extraJars,
            legacyCSharp = command.legacyCSharp,
        )
            .also { templates[templates.indexOfFirst { t -> t.id == command.id }] = it }
    }

    override fun setNextUploadSuggestion(caller: CallerContext, id: TemplateId, suggestion: java.time.LocalDateTime?) =
        changing("setNextUploadSuggestion ${id.value} $suggestion") {
            stored(id).copy(nextUploadSuggestion = suggestion).also { templates[templates.indexOfFirst { t -> t.id == id }] = it }
        }

    override fun duplicate(caller: CallerContext, id: TemplateId) = changing("duplicate ${id.value}") {
        stored(id).let { it.copy(id = nextId(), name = "${it.name} (Kopie)") }.also { templates += it }
    }

    override fun move(caller: CallerContext, command: MoveTemplate) = changing("move ${command.id.value} ${command.direction}") {
        // Like the service (DEC Q178): the neighbour among the templates in use.
        val inUse = templates.filter { it.id !in binned }
        val position = inUse.indexOfFirst { it.id == command.id } + if (command.direction == MoveDirection.UP) -1 else 1
        val index = templates.indexOfFirst { it.id == command.id }
        val other = templates.indexOf(inUse[position])
        templates[index] = templates[other].also { templates[other] = templates[index] }
    }

    override fun remove(caller: CallerContext, id: TemplateId) = changing("remove ${id.value}") { binned += id; Unit }

    override fun removeAll(caller: CallerContext, accountId: AccountId) = changing("removeAll ${accountId.value}") {
        templates.filter { it.accountId == accountId && it.id !in binned }.onEach { binned += it.id }.size
    }

    private fun nextId() = TemplateId((templates.maxOfOrNull { it.id.value } ?: 0) + 1)
}

/** The stored categories and languages of an account (DEC Q106). */
class FakeCatalog(private val inCore: () -> Boolean = { true }) : CategoryLanguagePort {
    var categories = listOf(VideoCategory("20", "Gaming"), VideoCategory("22", "Menschen & Blogs"))
    var languages = listOf(VideoLanguage("de", "de", "Deutsch"), VideoLanguage("en", "en", "Englisch"))

    override fun categories(caller: CallerContext, accountId: AccountId) = UseCaseResult.Success(categories).also { check(inCore()) }
    override fun languages(caller: CallerContext, accountId: AccountId) = UseCaseResult.Success(languages).also { check(inCore()) }
    override fun refreshCategories(caller: CallerContext, accountId: AccountId) = error("unused")
    override fun refreshLanguages(caller: CallerContext, accountId: AccountId) = error("unused")
}
