package ink.stroh.stfuok.core.port.inbound

/** Inbound port for Legacy C# Support (DEC X12, CS3 P4, P5): the folder of the old installation. */
interface LegacyCSharpSupportPort {
    /** The folder of the user's old stfu installation; blank while it is not set. */
    @RequiresPermission(Permission.READ)
    fun folder(caller: CallerContext): UseCaseResult<String>

    /** Stores [folder] as given; it names the DLLs that will run, so EDIT_SCRIPTS (CS3 P4). */
    @RequiresPermission(Permission.EDIT_SCRIPTS)
    fun saveFolder(caller: CallerContext, folder: String): UseCaseResult<String>
}
