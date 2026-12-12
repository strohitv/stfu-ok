package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.core.port.outbound.YouTubeListing
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import java.net.URI
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** The category and language listing on the mock transport (analysis/03 Y13, Y14, DEC Q106). */
class GoogleCategoryLanguageSourceTest {

    private val google = FakeGoogle(SignedInChannel("UC-1", "Channel one", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forChannels(store).set(
            "UC-1",
            StoredCredential().setAccessToken("access-1").setRefreshToken("refresh-1").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val client = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))
    private val source = GoogleCategoryLanguageSource(
        GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60))),
    )

    private fun category(id: Int, title: String, assignable: Boolean) =
        """{"kind":"youtube#videoCategory","id":"$id","snippet":{"title":"$title","assignable":$assignable,"channelId":"UC-youtube"}}"""

    /** "<method> <path> <sorted query>" of each call to Google. */
    private fun calls() = google.requests.map { request ->
        val url = URI(request.split(" ")[1])
        "${request.substringBefore(' ')} ${url.path} " + FakeGoogle.parameters(url.rawQuery).toSortedMap().map { (k, v) -> "$k=$v" }.joinToString(" ")
    }

    /** analysis/03 Y13, DEC Q106: only categories a video can get; region and language as asked. */
    @Test
    fun onlyAssignableCategoriesAreListed() {
        google.categories["AT de"] = listOf(category(20, "Gaming", true), category(18, "Kurzfilme", false), category(10, "Musik", true))

        val listing = source.categories(AccountId("UC-1"), "AT", "de")

        assertEquals(YouTubeListing.Listed(listOf(VideoCategory("20", "Gaming"), VideoCategory("10", "Musik"))), listing)
        assertEquals(listOf("GET /youtube/v3/videoCategories hl=de part=snippet regionCode=AT"), calls())
    }
}
