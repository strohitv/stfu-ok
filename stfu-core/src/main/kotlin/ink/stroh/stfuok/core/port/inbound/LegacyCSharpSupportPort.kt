package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck

/** Inbound port for Legacy C# Support (DEC X12, CS3 P4, P5): the folder of the old installation and its requirements. */
interface LegacyCSharpSupportPort {
    /** The folder of the user's old stfu installation; blank while it is not set. */
    @RequiresPermission(Permission.READ)
    fun folder(caller: CallerContext): UseCaseResult<String>

    /** Stores [folder] as given; it names the DLLs that will run, so EDIT_SCRIPTS (CS3 P4). */
    @RequiresPermission(Permission.EDIT_SCRIPTS)
    fun saveFolder(caller: CallerContext, folder: String): UseCaseResult<String>

    /** Checks the requirements for the saved folder now, without a cache (CS3 P5). */
    @RequiresPermission(Permission.READ)
    fun requirements(caller: CallerContext): UseCaseResult<LegacyCSharpCheck>

    /**
     * BUG4: checks the requirements for [folder] now, without saving it (a folder entered in the settings). It runs that
     * folder's DLLs, so EDIT_SCRIPTS, as [saveFolder].
     */
    @RequiresPermission(Permission.EDIT_SCRIPTS)
    fun check(caller: CallerContext, folder: String): UseCaseResult<LegacyCSharpCheck>
}
