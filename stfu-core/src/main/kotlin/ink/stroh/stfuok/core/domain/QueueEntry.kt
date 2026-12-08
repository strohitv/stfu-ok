package ink.stroh.stfuok.core.domain

/** A video in the upload queue with its state and the skip flag of the old app ("ShouldBeSkipped"). */
data class QueueEntry(
    val accountId: AccountId,
    val templateId: TemplateId,
    val videoFile: String,
    val state: JobState = JobState.NOT_STARTED,
    val skipped: Boolean = false,
) {
    companion object {
        /** The entry takes the account of its template when it is created and keeps it (spec/06 rule 1). */
        fun forTemplate(template: Template, videoFile: String) = QueueEntry(template.accountId, template.id, videoFile)
    }
}
