package ink.stroh.stfuok.core.domain

/** Why a job is in the ERROR state (DEC Q22a, Q33g). Stable: never rename. */
enum class JobError {
    /** The attempts of a step are used up (failures and quota waits). */
    UPLOAD_FAILED,

    /** The account's authorization failed; not retried. */
    AUTHORIZATION_FAILED,
}
