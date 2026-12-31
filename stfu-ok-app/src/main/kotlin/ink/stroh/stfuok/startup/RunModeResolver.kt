package ink.stroh.stfuok.startup

/** Derives the run mode from the command line arguments. */
object RunModeResolver {
    fun resolve(args: List<String>): RunMode = RunMode.DESKTOP
}
