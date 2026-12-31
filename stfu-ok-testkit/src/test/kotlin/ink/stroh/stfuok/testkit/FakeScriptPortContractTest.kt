package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ScriptOutcome

class FakeScriptPortContractTest : ScriptPortContract() {
    override val answerCode = "answer"
    override val compileErrorCode = "broken"
    override val runtimeErrorCode = "failing"
    override val port = FakeScriptPort().apply {
        outcomes[answerCode] = ScriptOutcome.Value("42")
        outcomes[compileErrorCode] = ScriptOutcome.CompileError("does not compile")
        outcomes[runtimeErrorCode] = ScriptOutcome.RuntimeError("fails")
    }
}
