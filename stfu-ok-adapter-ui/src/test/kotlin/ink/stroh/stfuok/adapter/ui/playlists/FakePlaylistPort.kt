package ink.stroh.stfuok.adapter.ui.playlists

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** The cached playlists per account; a refresh gives [fromYouTube] or [refusal]. Calls are recorded and checked to run on the core. */
class FakePlaylistPort(private val inCore: () -> Boolean = { true }) : PlaylistPort {
    val cached = mutableMapOf<AccountId, List<Playlist>>()
    var fromYouTube: List<Playlist> = emptyList()
    var readRefusal: UseCaseError? = null
    var refusal: UseCaseError? = null
    val calls = mutableListOf<String>()

    private fun call(name: String) {
        check(inCore()) { "$name outside the core executor" }
        calls += name
    }

    override fun playlists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>> {
        call("playlists ${accountId.value}")
        return readRefusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(cached[accountId].orEmpty())
    }

    override fun refreshPlaylists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>> {
        call("refreshPlaylists ${accountId.value}")
        refusal?.let { return UseCaseResult.Failure(it) }
        cached[accountId] = fromYouTube
        return UseCaseResult.Success(fromYouTube)
    }
}
