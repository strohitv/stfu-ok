package ink.stroh.stfuok.core.domain

/** A video in the upload queue. Its states, versions and further fields follow in C3. */
data class QueueEntry(val accountId: AccountId, val templateId: TemplateId, val videoFile: String) {
    companion object {
        /** The entry takes the account of its template when it is created and keeps it (spec/06 rule 1). */
        fun forTemplate(template: Template, videoFile: String) = QueueEntry(template.accountId, template.id, videoFile)
    }
}
