package ink.stroh.stfuok.startup

/** Entry logic behind main(): passes the command line on to the application start. */
object Launcher {
    fun launch(args: Array<String>, start: (Array<String>) -> Unit) = start(args)
}
