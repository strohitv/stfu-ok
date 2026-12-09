package ink.stroh.stfuok.core.port.inbound

/** Inbound port of the Updater (Automatic Update, ADD 10, analysis/02 U44-U45, DEC Q61-Q66, SC14). */
interface UpdatePort {
    /** The newest release above the installed version, or null; a failed check is only logged (DEC Q66). */
    @RequiresPermission(Permission.READ)
    fun check(caller: CallerContext): UseCaseResult<UpdateOffer?>

    /** Downloads, verifies and hands over the offered update (DEC Q62, Q64, Q66); on success the app must exit. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun install(caller: CallerContext, command: InstallUpdate): UseCaseResult<UpdateInstallation>
}

data class InstallUpdate(val version: String)

enum class UpdateInstallation { HANDED_OVER }

data class UpdateOffer(
    val version: String,
    val releaseNotes: Map<String, String>,
    /** False on platforms that only point to the release (DEC Q10). */
    val installable: Boolean,
    val link: String? = null,
)
