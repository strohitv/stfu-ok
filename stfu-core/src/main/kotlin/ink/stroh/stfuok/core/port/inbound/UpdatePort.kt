package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.ReleaseNotes

/** Inbound port of the Updater (Automatic Update, ADD 10, analysis/02 U44-U45, DEC Q61-Q66, SC14). */
interface UpdatePort {
    /** The newest release above the installed version, or null; a failed check is only logged (DEC Q66). */
    @RequiresPermission(Permission.READ)
    fun check(caller: CallerContext): UseCaseResult<UpdateOffer?>

    /** Starts downloading, verifying and handing over the offered update (DEC Q62, Q64, Q66, J1); the outcome is an event. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun install(caller: CallerContext, command: InstallUpdate): UseCaseResult<UpdateInstallation>

    /**
     * Called once per start: the release notes to show, or null. They show at every start while the setting is on
     * (as in the old app, SC14) and once after an update (DEC Q65); the started version is remembered.
     */
    @RequiresPermission(Permission.READ)
    fun releaseNotesAtStart(caller: CallerContext): UseCaseResult<ReleaseNotes?>

    /** The release notes of the installed version at any time (Hilfe > "Neue Funktionen"), or null if there are none. */
    @RequiresPermission(Permission.READ)
    fun releaseNotes(caller: CallerContext): UseCaseResult<ReleaseNotes?>

    @RequiresPermission(Permission.READ)
    fun options(caller: CallerContext): UseCaseResult<UpdaterOptions>

    /** "Beim nächsten Start anzeigen" and the opt-in to pre-releases (SC14, DEC Q61). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun changeOptions(caller: CallerContext, options: UpdaterOptions): UseCaseResult<UpdaterOptions>

    /** Drops an update waiting for the run to end; it is never installed (DEC Q62). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun cancelPendingInstall(caller: CallerContext): UseCaseResult<Unit>
}

/** [timing] answers the question asked while uploads run (DEC Q62); without it a running upload refuses the install. */
data class InstallUpdate(val version: String, val timing: InstallTiming? = null)

enum class InstallTiming { NOW, AFTER_UPLOADS }

/**
 * DOWNLOADING: download and verification run (DEC J1); the outcome follows as an event: UPDATE_HANDED_OVER (the app
 * must exit now), UPDATE_PENDING (verified, installs when the run ends, DEC Q62) or UPDATE_FAILED with the code.
 */
enum class UpdateInstallation { DOWNLOADING }

data class UpdateOffer(
    val version: String,
    val releaseNotes: Map<String, ReleaseNotes>,
    /** False on platforms that only point to the release (DEC Q10). */
    val installable: Boolean,
    val link: String? = null,
)

/** The Updater settings a user changes. */
data class UpdaterOptions(val showReleaseNotes: Boolean, val includePreReleases: Boolean)
