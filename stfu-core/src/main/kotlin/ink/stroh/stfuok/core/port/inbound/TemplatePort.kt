package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.LocalDateTime

/** Inbound port for templates (DEC Q160, Q167-Q180): no version, the last change wins. */
interface TemplatePort {
    /** The account's templates in their order, without those in the recycle bin (DEC T4, Q178). */
    @RequiresPermission(Permission.READ)
    fun list(caller: CallerContext, accountId: AccountId): UseCaseResult<List<TemplateSummary>>

    /** Every value of a template, also of one in the recycle bin (DEC Q178). */
    @RequiresPermission(Permission.READ)
    fun template(caller: CallerContext, id: TemplateId): UseCaseResult<Template>

    /** A new template with the defaults and the stored "made for kids" default (DEC Q167, B3, P3), at the end. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun create(caller: CallerContext, command: CreateTemplate): UseCaseResult<Template>

    /**
     * Changes every value of a template except its scripts, extra JARs and next upload suggestion (DEC Q167), which
     * keep their stored values like its account and recycle bin mark; a template in the bin is not found (DEC Q178).
     */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun update(caller: CallerContext, template: Template): UseCaseResult<Template>

    /** "Veröffentlichungsdatum nächstes Video": sets or clears (null) only the next upload suggestion (DEC Q182). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun setNextUploadSuggestion(caller: CallerContext, id: TemplateId, suggestion: LocalDateTime?): UseCaseResult<Template>

    /** The preparation and cleanup scripts, the extra JAR list and the Legacy C# Support flag (DEC Q167, CS3 P3); scripts run code, so EDIT_SCRIPTS. */
    @RequiresPermission(Permission.EDIT_SCRIPTS)
    fun updateScripts(caller: CallerContext, command: UpdateTemplateScripts): UseCaseResult<Template>

    /** "⁂": a copy of every value and planned video, named "<name> (Kopie)", without the next upload suggestion (DEC Q167). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun duplicate(caller: CallerContext, id: TemplateId): UseCaseResult<Template>

    /** "↑" / "↓": exchanges places with the account's neighbour that is not in the recycle bin (DEC Q167, Q178). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun move(caller: CallerContext, command: MoveTemplate): UseCaseResult<Unit>

    /** "-": moves a template to the recycle bin (DEC Q168, Q175); every reference to it stays. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun remove(caller: CallerContext, id: TemplateId): UseCaseResult<Unit>

    /** "x": moves every template of the account in use to the recycle bin (DEC Q178); gives their number. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun removeAll(caller: CallerContext, accountId: AccountId): UseCaseResult<Int>
}

data class MoveTemplate(val id: TemplateId, val direction: MoveDirection)

data class UpdateTemplateScripts(
    val id: TemplateId,
    val preparationScript: String,
    val cleanupScript: String,
    val extraJars: String,
    /** Legacy C# Support (DEC X12, CS3 P3); it decides which code runs, so it changes only here. */
    val legacyCSharp: Boolean = false,
)

data class TemplateSummary(val id: TemplateId, val name: String)

data class CreateTemplate(val accountId: AccountId, val name: String)
