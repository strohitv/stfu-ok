package ink.stroh.stfuok.playlistservice.setup

/** Records every command; [answers] by the command's first words, else exit code 0 and no output. */
class RecordingRunner : CommandRunner {
    val commands = mutableListOf<List<String>>()
    val inputs = mutableListOf<String?>()
    val answers = mutableMapOf<String, CommandResult>()

    override fun run(command: List<String>, input: String?): CommandResult {
        commands += command
        inputs += input
        return answers.entries.firstOrNull { command.joinToString(" ").startsWith(it.key) }?.value ?: CommandResult(0, "")
    }

    fun lines() = commands.map { it.joinToString(" ") }
}
