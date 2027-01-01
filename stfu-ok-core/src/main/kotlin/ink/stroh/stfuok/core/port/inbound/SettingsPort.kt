package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.Appearance
import ink.stroh.stfuok.core.domain.EndActionSettings
import java.time.Duration

/** Inbound port for the settings dialog: AutoUploader settings and the "made for kids" default (DEC Q149-Q151, P1). */
interface SettingsPort {
    @RequiresPermission(Permission.READ)
    fun settings(caller: CallerContext): UseCaseResult<SettingsView>

    /** Stores [settings]; the AutoUploader uses them from its next start (DEC Q149, P4). */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun saveSettings(caller: CallerContext, settings: EditSettings): UseCaseResult<SettingsView>
}

/** The editable settings; [safetyRescanInterval] null means no safety rescan (DEC Q31b). */
data class SettingsView(
    val pollingInterval: Duration,
    val safetyRescanInterval: Duration?,
    val stabilityPeriod: Duration,
    val ignoredFiles: String,
    val madeForKidsDefault: Boolean,
    /** The command line and script of the end actions (DEC I2, V1). */
    val endActions: EndActionSettings = EndActionSettings(),
    /** The language of the user interface ("de", "en"), null until chosen (DEC Q242); a change counts from the next start. */
    val language: String? = null,
    /** KB4 P7: "Kein Tray-Symbol sichtbar". */
    val noVisibleTray: Boolean = false,
    /** AC4b P1 (DEC X11): "Darstellung". */
    val appearance: Appearance = Appearance.SYSTEM,
)

/** The values to store, checked against the minimums (DEC P2); [safetyRescanInterval] null switches it off. */
data class EditSettings(
    val pollingInterval: Duration,
    val safetyRescanInterval: Duration?,
    val stabilityPeriod: Duration,
    val ignoredFiles: String,
    val madeForKidsDefault: Boolean,
    /** Stored as given; checked only when a run starts with that end action (DEC Q120, I3, V1). */
    val endActions: EndActionSettings = EndActionSettings(),
    /** The chosen language, null keeps it unchosen (DEC Q242). */
    val language: String? = null,
    /** KB4 P7: "Kein Tray-Symbol sichtbar". */
    val noVisibleTray: Boolean = false,
    /** AC4b P1 (DEC X11): "Darstellung"; it takes effect at once. */
    val appearance: Appearance = Appearance.SYSTEM,
)
