package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.outbound.FileSystemPort

/**
 * Moves an uploaded video into its directory's move target (ADD 3, analysis/05 2.5, DEC Q46): a numbered name
 * on collision, a failure is logged and never fails the job.
 */
class MoveAfterUpload(private val fs: FileSystemPort, private val rules: PathRules, private val log: System.Logger) {

    /** Moves [videoFile] into [targetDirectory]; returns the new path, or [videoFile] when it stayed where it was. */
    fun move(videoFile: String, targetDirectory: String): String {
        val target = rules.resolve(targetDirectory, rules.fileName(videoFile))
        fs.move(videoFile, target)
        return target
    }
}
