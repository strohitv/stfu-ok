package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.outbound.FileOperation
import ink.stroh.stfuok.core.port.outbound.FileSystemPort

/**
 * Moves an uploaded video into its directory's move target (ADD 3, analysis/05 2.5, DEC Q46): a numbered name
 * on collision, a failure is logged and never fails the job.
 */
class MoveAfterUpload(
    private val fs: FileSystemPort,
    private val rules: PathRules,
    private val log: System.Logger = System.getLogger(MoveAfterUpload::class.java.name),
) {

    /** Moves [videoFile] into [targetDirectory]; returns the new path, or [videoFile] when it stayed where it was. */
    fun move(videoFile: String, targetDirectory: String): String {
        if (fs.stat(videoFile) == null) return videoFile
        val created = fs.createDirectory(targetDirectory)
        if (created is FileOperation.Failed) return failed(videoFile, targetDirectory, created)
        val target = freeTarget(targetDirectory, rules.fileName(videoFile))
        val moved = fs.move(videoFile, target)
        if (moved is FileOperation.Failed) return failed(videoFile, targetDirectory, moved)
        return target
    }

    private fun failed(videoFile: String, targetDirectory: String, failure: FileOperation.Failed): String {
        log.log(System.Logger.Level.WARNING, "Move after upload of {0} to {1} failed: {2}", videoFile, targetDirectory, failure.reason)
        return videoFile
    }

    /** The name itself, else "<name> (2)<ext>", "<name> (3)<ext>", ... whichever is free first. */
    private fun freeTarget(directory: String, name: String): String {
        val dot = name.lastIndexOf('.')
        val (base, extension) = if (dot >= 0) name.substring(0, dot) to name.substring(dot) else name to ""
        return (sequenceOf(name) + generateSequence(2) { it + 1 }.map { "$base ($it)$extension" })
            .map { rules.resolve(directory, it) }
            .first { fs.stat(it) == null }
    }
}
