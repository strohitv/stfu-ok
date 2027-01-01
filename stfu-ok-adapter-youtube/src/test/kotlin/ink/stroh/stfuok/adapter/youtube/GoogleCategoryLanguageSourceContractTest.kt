package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.CategoryLanguageSourceContract
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import java.time.Duration

class GoogleCategoryLanguageSourceContractTest : CategoryLanguageSourceContract() {
    private val google = FakeGoogle(SignedInChannel("UC-contract", "Vertrag", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forChannels(store).set(
            "UC-contract",
            StoredCredential().setAccessToken("access-1").setRefreshToken("refresh-1").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val client = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))

    override val source = GoogleCategoryLanguageSource(
        GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60))),
    )

    override fun offersCategories(account: AccountId, region: String, hl: String, categories: List<VideoCategory>) {
        google.categories["$region $hl"] = categories.map {
            """{"kind":"youtube#videoCategory","id":"${it.id}","snippet":{"title":"${it.title}","assignable":true,"channelId":"UC-youtube"}}"""
        }
    }

    override fun offersLanguages(account: AccountId, hl: String, languages: List<VideoLanguage>) {
        google.languages[hl] = languages.map {
            """{"kind":"youtube#i18nLanguage","id":"${it.id}","snippet":{"hl":"${it.hl}","name":"${it.name}"}}"""
        }
    }
}
