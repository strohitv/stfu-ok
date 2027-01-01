package ink.stroh.stfuok.adapter.ui.templatebin

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.BinnedTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.TemplateBinPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** The bin in memory; records every call; [refusal] refuses the next change. */
class FakeTemplateBinPort(private val inCore: () -> Boolean = { true }) : TemplateBinPort {
    val binned = mutableListOf<BinnedTemplate>()
    val calls = mutableListOf<String>()
    var refusal: UseCaseError? = null

    private fun called(call: String): UseCaseError? {
        check(inCore()) { "$call outside the core executor" }
        calls += call
        return refusal?.also { refusal = null }
    }

    override fun binned(caller: CallerContext, accountId: AccountId): UseCaseResult<List<BinnedTemplate>> {
        called("binned ${accountId.value}")
        return UseCaseResult.Success(binned.toList())
    }

    override fun restore(caller: CallerContext, id: TemplateId): UseCaseResult<Unit> =
        called("restore ${id.value}")?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(Unit).also { binned.removeAll { it.id == id } }

    override fun deleteForever(caller: CallerContext, id: TemplateId): UseCaseResult<Unit> =
        called("deleteForever ${id.value}")?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(Unit).also { binned.removeAll { it.id == id } }

    override fun emptyBin(caller: CallerContext, accountId: AccountId): UseCaseResult<Int> =
        called("emptyBin ${accountId.value}")?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(binned.size).also { binned.clear() }
}
