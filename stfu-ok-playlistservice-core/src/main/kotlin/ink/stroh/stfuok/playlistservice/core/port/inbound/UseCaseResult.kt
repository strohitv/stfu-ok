package ink.stroh.stfuok.playlistservice.core.port.inbound

/** Result of a use case of the playlist service. */
sealed interface UseCaseResult<out T> {
    data class Success<out T>(val value: T) : UseCaseResult<T>
}
