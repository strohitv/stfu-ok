package ink.stroh.stfuok.core.domain

/** The constants every script and code block sees (analysis/06 1.3, SC9: fileext keeps the dot). */
object ScriptConstants {
    fun of(videoFile: String, templateName: String, rules: PathRules): Map<String, String> {
        val separators = rules.separators.toCharArray()
        val cut = videoFile.lastIndexOfAny(separators)
        val folder = if (cut >= 0) videoFile.substring(0, cut) else ""
        val nameWithExtension = videoFile.substring(cut + 1)
        val dot = nameWithExtension.lastIndexOf('.')
        return mapOf(
            "file" to videoFile,
            "filename" to if (dot >= 0) nameWithExtension.substring(0, dot) else nameWithExtension,
            "fileext" to if (dot >= 0) nameWithExtension.substring(dot) else "",
            "filenameext" to nameWithExtension,
            "folder" to folder,
            "foldername" to folder.substring(folder.lastIndexOfAny(separators) + 1),
            "template" to templateName,
        )
    }
}
