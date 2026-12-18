package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import java.time.Duration
import java.time.Instant

/** Types of events; progress events can be throttled per subscriber (spec/10 rule 9). Stable: never rename. */
enum class EventType(val progress: Boolean) {
    WATCH_PATH_ADDED(false),

    /** A watched directory's settings changed (DEC Q155); entity "watchPath:<id>", data "directory". */
    WATCH_PATH_CHANGED(false),

    /** A watched directory was removed (DEC Q155); entity "watchPath:<id>", data "directory". */
    WATCH_PATH_REMOVED(false),

    /** A template was created or duplicated (DEC Q167); entity "template:<id>", data "name". */
    TEMPLATE_ADDED(false),

    /** A template's values, scripts or place changed (DEC Q167); entity "template:<id>", data "name". */
    TEMPLATE_CHANGED(false),

    /** A template went to the recycle bin (DEC Q168); entity "template:<id>", data "name". */
    TEMPLATE_REMOVED(false),

    /** A template was deleted for good from the recycle bin (DEC Q175, Z3); entity "template:<id>", data "name". */
    TEMPLATE_DELETED(false),
    UPLOAD_PROGRESS(true),

    /** A step of a job starts, also again after a wait (DEC Q143); entity "queueEntry:<id>", data "step". */
    UPLOAD_STEP_STARTED(false),
    QUEUE_ENTRY_ADDED(false),
    QUEUE_ENTRY_CHANGED(false),
    QUEUE_ENTRY_REMOVED(false),
    ARCHIVE_ENTRY_ADDED(false),
    ARCHIVE_ENTRY_REMOVED(false),
    DIRECTORY_MODE_CHANGED(false),

    /** Once per job after its post-upload actions and the archive, with the final path (DEC Q45; for C13, C14). */
    QUEUE_ENTRY_COMPLETED(false),

    /** The run's state or end action changed (DEC Q47); entity "run". */
    RUN_STATE_CHANGED(false),

    /** A shutdown waits until "dueAt" and can be cancelled (DEC Q47b); entity "run". */
    END_ACTION_PENDING(false),

    /** The installer has the update (ADD 10, DEC Q64); the app must exit now. Entity "update", data "version". */
    UPDATE_HANDED_OVER(false),

    /** An update could not be downloaded, verified or handed over (DEC Q62, Q66, J1). Data "version" and "code". */
    UPDATE_FAILED(false),

    /** A verified update waits for the run's end (DEC Q62, J1). Entity "update", data "version". */
    UPDATE_PENDING(false),

    /** A channel was signed in or re-authorized (DEC Q96); entity "account:<id>". */
    ACCOUNT_SIGNED_IN(false),

    /** A sign-in ended without authorization; entity "signIn", data "code" (an ErrorCode name). */
    SIGN_IN_FAILED(false),

    /** The global mail login was signed in (DEC Q97); entity "mail". */
    MAIL_SIGNED_IN(false),

    /** A channel was signed out; its data stays (DEC A1). Entity "account:<id>". */
    ACCOUNT_SIGNED_OUT(false),

    /** The global mail login was signed out (DEC Q97); entity "mail". */
    MAIL_SIGNED_OUT(false),
}

/**
 * A self-contained event (spec/09 rule 3): its type, the entity it is about
 * ("<kind>:<id>"), the owning account if any, the sequence number of the
 * event within its entity, the time and plain data. Subscribers may run in
 * another process later, so nothing here refers to live objects.
 */
data class Event(
    val type: EventType,
    val entityId: String,
    val accountId: AccountId?,
    val sequence: Long,
    val timestamp: Instant,
    val data: Map<String, String>,
)

fun interface EventSubscriber {
    fun onEvent(event: Event)
}

fun interface Subscription {
    fun close()
}

/** Inbound port to follow events; several subscribers at the same time (spec/09 rule 3). */
interface EventPort {
    /**
     * Follows all events. With a [progressInterval] above zero, progress
     * events reach this subscriber at most once per interval and entity, so
     * that a terminal or web client is not flooded (spec/10 rule 9).
     */
    @RequiresPermission(Permission.READ)
    fun subscribe(caller: CallerContext, progressInterval: Duration = Duration.ZERO, subscriber: EventSubscriber): UseCaseResult<Subscription>

    /**
     * Snapshot query for clients that connect late: the latest event of each
     * entity. Subscribe first, then take the snapshot, and skip events whose
     * sequence is not higher than the snapshot's for their entity.
     */
    @RequiresPermission(Permission.READ)
    fun snapshot(caller: CallerContext): UseCaseResult<List<Event>>
}
