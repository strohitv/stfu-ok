package ink.stroh.stfuok.core.port.inbound

import java.time.Duration

/** Inbound port for the settings dialog: AutoUploader settings and the "made for kids" default (DEC Q149-Q151, P1). */
interface SettingsPort {
    @RequiresPermission(Permission.READ)
    fun settings(caller: CallerContext): UseCaseResult<SettingsView>
}

/** The editable settings; [safetyRescanInterval] null means no safety rescan (DEC Q31b). */
data class SettingsView(
    val pollingInterval: Duration,
    val safetyRescanInterval: Duration?,
    val stabilityPeriod: Duration,
    val ignoredFiles: String,
    val madeForKidsDefault: Boolean,
)
