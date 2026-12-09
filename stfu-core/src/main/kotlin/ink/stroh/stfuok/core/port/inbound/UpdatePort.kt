package ink.stroh.stfuok.core.port.inbound

/** Inbound port of the Updater (Automatic Update, ADD 10, analysis/02 U44-U45, DEC Q61-Q66, SC14). */
interface UpdatePort {
    /** The newest release above the installed version, or null; a failed check is only logged (DEC Q66). */
    @RequiresPermission(Permission.READ)
    fun check(caller: CallerContext): UseCaseResult<UpdateOffer?>
}

data class UpdateOffer(
    val version: String,
    val releaseNotes: Map<String, String>,
    /** False on platforms that only point to the release (DEC Q10). */
    val installable: Boolean,
    val link: String? = null,
)
