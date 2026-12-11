package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.testkit.ScriptPortContract

class KotlinScriptPortContractTest : ScriptPortContract() {
    override val port = untimedPort()
    override val answerCode = "6 * 7"
    override val compileErrorCode = "nope("
    override val runtimeErrorCode = "error(\"fails\")"
}
