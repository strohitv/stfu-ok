package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.testkit.ScriptPortContract
import java.nio.file.Path

class KotlinScriptPortContractTest : ScriptPortContract() {
    override val port = KotlinScriptPort(Path.of("."))
    override val answerCode = "6 * 7"
    override val compileErrorCode = "nope("
    override val runtimeErrorCode = "error(\"fails\")"
}
