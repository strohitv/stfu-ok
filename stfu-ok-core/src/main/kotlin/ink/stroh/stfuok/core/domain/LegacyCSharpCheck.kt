package ink.stroh.stfuok.core.domain

/** CS3 P5: the requirements of Legacy C# Support (DEC X12), in the order they are checked. */
enum class LegacyCSharpRequirement {
    /** Windows only (DEC Q362). */
    WINDOWS,

    /** The folder is set and exists. */
    FOLDER,

    /** STFU.AutoUploader.exe is in the folder. */
    PROGRAM,

    /** The Roslyn DLLs and their support DLLs are in its lib folder. */
    ROSLYN,

    /** lib\STFU.Lib.Youtube.Automation.dll for the standard functions (DEC Q357). */
    STANDARD_FUNCTIONS,

    /** The host starts, answers and runs a first script (analysis/17 P3 points 3 and 4). */
    DOTNET,
}

/** The answer of the requirements check: met, or the first requirement that is not met (CS3 P5). */
sealed interface LegacyCSharpCheck {
    data object Met : LegacyCSharpCheck

    /** [detail] names what is missing, for example the missing files. */
    data class Missing(val requirement: LegacyCSharpRequirement, val detail: String) : LegacyCSharpCheck
}
