package ink.stroh.stfuok.core.port.inbound

/** Who calls a use case; not the YouTube account (spec/09 rule 9). */
enum class CallerKind {
    LOCAL_DESKTOP,
    LOCAL_CLI,
    WEB_CLIENT,
    REMOTE_UPLOADER,
}

/** Permission levels that use cases are tagged with (spec/09 rules 9 and 10). Stable: never rename. */
enum class Permission {
    READ,
    CONTROL_QUEUE,
    CHANGE_CONFIGURATION,
    EDIT_SCRIPTS,

    /** The JSON export of all user data (DEC Q79). */
    EXPORT_DATA,
}

/** The small caller context an inbound adapter passes to every use case. */
data class CallerContext(val kind: CallerKind, val permissions: Set<Permission>) {
    companion object {
        /** The only caller for now: the local desktop UI with full permissions. */
        val LOCAL_DESKTOP = CallerContext(CallerKind.LOCAL_DESKTOP, Permission.entries.toSet())
    }
}

/** Tags an inbound port method with the permission its caller needs; enforced by PermissionEnforcement. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class RequiresPermission(val value: Permission)
