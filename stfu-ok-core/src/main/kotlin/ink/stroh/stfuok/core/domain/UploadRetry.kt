package ink.stroh.stfuok.core.domain

import java.time.Duration

/** Per-step retry of the upload routine: the old app's constants, made configurable (ADD 5, analysis/04 3.1). */
data class UploadRetry(val maxAttempts: Int = 10, val wait: Duration = Duration.ofSeconds(90))
