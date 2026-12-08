package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId

/** Outbound port: storage of templates. Only lookup for now; C4 extends it (DEC Q22f). */
interface TemplateRepository {
    fun find(id: TemplateId): Template?
}
