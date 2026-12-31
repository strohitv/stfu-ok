package ink.stroh.stfuok.adapter.ui.a11y

import java.util.Locale
import java.util.ResourceBundle
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC3 test 9, P7 (WCAG 3.3.3): the error texts of the review in docs/analysis/16-accessibility.md section 2b that did
 * not say how to fix what is wrong, now do, in German and in English.
 */
class ErrorTextsTest {
    // The base bundle is German; asking for Locale.GERMAN would fall back to the machine's locale.
    private val german = ResourceBundle.getBundle("i18n/messages", Locale.ROOT)
    private val english = ResourceBundle.getBundle("i18n/messages", Locale.ENGLISH)

    private val reworded = mapOf(
        "error.categoriesNotLoaded" to ("Die Kategorien konnten nicht geladen werden. Bitte später erneut versuchen." to
            "The categories could not be loaded. Please try again later."),
        "error.languagesNotLoaded" to ("Die Sprachen konnten nicht geladen werden. Bitte später erneut versuchen." to
            "The languages could not be loaded. Please try again later."),
        "error.updateDownloadFailed" to ("Das Update konnte nicht heruntergeladen werden. Bitte später erneut versuchen." to
            "The update could not be downloaded. Please try again later."),
        "error.signInFailed" to ("Die Anmeldung bei Google ist fehlgeschlagen. Bitte erneut anmelden." to
            "The sign-in at Google failed. Please sign in again."),
        "queue.error.THUMBNAIL_REJECTED" to ("YouTube hat das Thumbnail nicht angenommen (erlaubt sind JPEG oder PNG bis 50 MiB). Das Video selbst ist hochgeladen." to
            "YouTube did not accept the thumbnail (JPEG or PNG up to 50 MiB are allowed). The video itself is uploaded."),
    )

    @Test
    fun theReviewedErrorsSayHowToFixThem() {
        assertEquals(reworded, reworded.keys.associateWith { german.getString(it) to english.getString(it) })
    }
}
