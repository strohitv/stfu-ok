package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.LocalDateTime

/** Outbound port: storage of templates. Only lookup for now; C4 extends it (DEC Q22f). */
interface TemplateRepository {
    /** Stores a new template; the result carries its new id (the given id is ignored). */
    fun add(template: Template): Template

    fun find(id: TemplateId): Template?

    /** The templates of [accountId] only, ordered by id (spec/06 rule 5); the export reads them (DEC Q80). */
    fun findByAccount(accountId: AccountId): List<Template>

    /** Stores the next upload suggestion of the template [id], nothing else of it (DEC Q42d). */
    fun saveNextUploadSuggestion(id: TemplateId, suggestion: LocalDateTime)
}
