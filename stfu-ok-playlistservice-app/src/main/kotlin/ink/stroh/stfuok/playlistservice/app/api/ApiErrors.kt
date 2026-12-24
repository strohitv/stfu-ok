package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.ErrorJson
import ink.stroh.stfuok.playlistservice.app.settings.ServiceSettingsException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.ErrorResponse
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

/** PS5 P11: what goes wrong before or outside a use case, as a JSON error with a stable code. */
@RestControllerAdvice
class ApiErrors {
    private val log = System.getLogger(ApiErrors::class.java.name)

    /** Bad JSON, a missing or mistyped field. */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun unreadable(): ResponseEntity<ErrorJson> = invalidRequest("The body is not valid JSON or lacks a field of the right type")

    /** A path or query value of the wrong type (an id, an instant, a state), or a missing one (the version). */
    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun mismatch(failure: MethodArgumentTypeMismatchException) = invalidRequest("Invalid value for ${failure.name}")

    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun missing(failure: MissingServletRequestParameterException) = invalidRequest("Missing ${failure.parameterName}")

    /** An invalid setting value (PS5 P5); the message names key and value. */
    @ExceptionHandler(ServiceSettingsException::class)
    fun invalidSetting(failure: ServiceSettingsException) = invalidRequest(failure.message.orEmpty())

    @ExceptionHandler(NoResourceFoundException::class)
    fun unknownPath(): ResponseEntity<ErrorJson> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorJson("NOT_FOUND", "NOT_FOUND", "There is no such path in this API"))

    /** Anything else: the details go to the log, the answer tells nothing about the inside (P11). */
    @ExceptionHandler(Exception::class)
    fun unexpected(failure: Exception): ResponseEntity<ErrorJson> {
        // Spring's own client errors (wrong method, media type, ...) keep their status.
        if (failure is ErrorResponse && failure.statusCode.is4xxClientError) {
            return ResponseEntity.status(failure.statusCode).body(ErrorJson(INVALID_REQUEST, INVALID_INPUT, "The request does not fit this path"))
        }
        log.log(System.Logger.Level.ERROR, "An API call failed unexpectedly", failure)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorJson("INTERNAL", "INTERNAL", "An unexpected error; the service log has the details"))
    }

    private fun invalidRequest(detail: String) =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ErrorJson(INVALID_REQUEST, INVALID_INPUT, detail))

    private companion object {
        const val INVALID_REQUEST = "INVALID_REQUEST"
        const val INVALID_INPUT = "INVALID_INPUT"
    }
}
