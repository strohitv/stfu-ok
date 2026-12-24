package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.core.port.inbound.ResultCategory
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** Every error answer of the API: a stable [code], its [category] and a [detail] for people (P11). */
data class ErrorJson(val code: String, val category: String, val detail: String)

/** PS5 P11: a use case's result as the HTTP answer. */
object ApiResults {
    fun <T> answer(result: UseCaseResult<T>, status: HttpStatus = HttpStatus.OK, json: (T) -> Any): ResponseEntity<Any> = when (result) {
        is UseCaseResult.Success -> ResponseEntity.status(status).body(json(result.value))
        is UseCaseResult.Failure -> ResponseEntity.status(statusOf(result.code.category))
            .body(ErrorJson(result.code.name, result.code.category.name, result.detail))
    }

    /** A use case without a value: 204 No Content when it succeeded. */
    fun empty(result: UseCaseResult<Unit>): ResponseEntity<Any> = when (result) {
        is UseCaseResult.Success -> ResponseEntity.noContent().build()
        is UseCaseResult.Failure -> answer(result) { it }
    }

    fun statusOf(category: ResultCategory): HttpStatus = when (category) {
        ResultCategory.INVALID_INPUT -> HttpStatus.BAD_REQUEST
        ResultCategory.NOT_FOUND -> HttpStatus.NOT_FOUND
        ResultCategory.CONFLICT -> HttpStatus.CONFLICT
        // The YouTube sign-in failed; 401 and 403 stay for the access key.
        ResultCategory.AUTHORIZATION_REQUIRED -> HttpStatus.UNPROCESSABLE_CONTENT
        ResultCategory.QUOTA, ResultCategory.TEMPORARY_FAILURE -> HttpStatus.SERVICE_UNAVAILABLE
    }
}
