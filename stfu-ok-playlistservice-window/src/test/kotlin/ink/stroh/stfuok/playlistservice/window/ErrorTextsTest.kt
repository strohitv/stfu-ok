package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.client.ClientError
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS7a item 30, P8: a text for every code the service gives, in both languages. */
class ErrorTextsTest {
    private val serviceCodes = listOf(
        "INVALID_VIDEO", "INVALID_PLAYLIST", "CHANNEL_NOT_FOUND", "TASK_NOT_FOUND", "VERSION_CONFLICT", "SIGN_IN_FAILED",
        "QUOTA_EXCEEDED", "YOUTUBE_UNAVAILABLE", "INVALID_REQUEST", "INTERNAL",
    )
    private val taskCodes = listOf(
        "NOT_PUBLISHED", "VIDEO_NOT_FOUND", "PLAYLIST_NOT_FOUND", "YOUTUBE_UNAVAILABLE", "QUOTA_EXCEEDED", "YOUTUBE_REFUSED", "SIGN_IN_REQUIRED",
    )

    @Test
    fun everyServiceAndTaskCodeHasItsOwnTextInGermanAndEnglish() {
        for (locale in listOf(Locale.GERMAN, Locale.ENGLISH)) {
            val texts = WindowTexts(locale)
            val errors = ErrorTexts(texts)
            val missing = serviceCodes.filter { errors.text(ClientError.ServiceError(400, it, "X", "d")) == texts.text("error.general", it, "d") } +
                taskCodes.filter { errors.taskError(it, "") == texts.text("taskError.unknown", it) }
            assertEquals(emptyList(), missing, "$locale")
        }
    }

    @Test
    fun anUnknownCodeOfANewerServiceShowsTheGeneralTextWithTheCode() {
        val errors = ErrorTexts(WindowTexts(Locale.GERMAN))

        assertEquals("Der Playlistservice meldet einen Fehler (NEW_CODE): detail", errors.text(ClientError.ServiceError(400, "NEW_CODE", "X", "detail")))
        assertTrue("NEW_TASK_CODE" in errors.taskError("NEW_TASK_CODE", ""))
    }
}
