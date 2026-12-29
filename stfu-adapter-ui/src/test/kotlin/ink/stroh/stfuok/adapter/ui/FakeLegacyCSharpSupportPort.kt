package ink.stroh.stfuok.adapter.ui

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** Legacy C# Support whose folder and check answer the test sets; [inCore] tells whether a call runs on the core executor. */
class FakeLegacyCSharpSupportPort(private val inCore: () -> Boolean = { true }) : LegacyCSharpSupportPort {
    var folder = ""
    var answer: LegacyCSharpCheck = LegacyCSharpCheck.Met

    /** The refusal of the next saves, when set. */
    var refusal: UseCaseError? = null

    /** Runs inside each requirements call, before its answer; lets tests look at the window meanwhile. */
    var onRequirements: () -> Unit = {}

    val calls = mutableListOf<String>()

    override fun folder(caller: CallerContext): UseCaseResult<String> = call("folder") { UseCaseResult.Success(folder) }

    override fun saveFolder(caller: CallerContext, folder: String): UseCaseResult<String> = call("saveFolder $folder") {
        refusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(folder.also { this.folder = it })
    }

    override fun requirements(caller: CallerContext): UseCaseResult<LegacyCSharpCheck> = call("requirements") {
        onRequirements()
        UseCaseResult.Success(answer)
    }

    /** BUG4: the answer for a given folder, else [answer]. */
    val answers = mutableMapOf<String, LegacyCSharpCheck>()

    override fun check(caller: CallerContext, folder: String): UseCaseResult<LegacyCSharpCheck> = call("check $folder") {
        UseCaseResult.Success(answers[folder] ?: answer)
    }

    private fun <T> call(name: String, answer: () -> T): T {
        check(inCore()) { "$name ran off the core executor" }
        calls += name
        return answer()
    }
}
