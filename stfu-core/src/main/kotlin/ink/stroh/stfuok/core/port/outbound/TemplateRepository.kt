package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.Instant
import java.time.LocalDateTime

/** Outbound port: storage of templates. Only lookup for now; C4 extends it (DEC Q22f). */
interface TemplateRepository {
    /** Stores a new template; the result carries its new id (the given id is ignored). */
    fun add(template: Template): Template

    fun find(id: TemplateId): Template?

    /** Stores every value of the template with the id of [template], its lists replaced (DEC Q167); null for an unknown id. */
    fun update(template: Template): Template?

    /** The templates of [accountId] only, ordered by id (spec/06 rule 5); the export reads them (DEC Q80). */
    fun findByAccount(accountId: AccountId): List<Template>

    /** Exchanges the places of two templates in the stored order (DEC Q167); new templates go to the end. */
    fun swapOrder(first: TemplateId, second: TemplateId)

    /** Moves a template to the recycle bin at [at], or back with null (DEC Q168, Q179); only here is [Template.removedAt] written. */
    fun saveRemovedAt(id: TemplateId, at: Instant?)

    /** Deletes the template for good (DEC Q175); the caller clears the references of paths first. */
    fun delete(id: TemplateId)

    /** Stores the next upload suggestion of the template [id], nothing else of it (DEC Q42d). */
    fun saveNextUploadSuggestion(id: TemplateId, suggestion: LocalDateTime)
}
