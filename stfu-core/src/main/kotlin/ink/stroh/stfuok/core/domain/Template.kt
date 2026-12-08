package ink.stroh.stfuok.core.domain

/** An upload template; it belongs to exactly one account (spec/06 rule 1). Its fields follow in C4. */
data class Template(val id: TemplateId, val accountId: AccountId)
