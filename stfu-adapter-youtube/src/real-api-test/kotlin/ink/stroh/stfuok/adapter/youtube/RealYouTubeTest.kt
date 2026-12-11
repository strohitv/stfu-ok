package ink.stroh.stfuok.adapter.youtube

import com.google.api.services.youtube.YouTube
import com.google.api.services.youtube.model.Video
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import java.awt.Desktop
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * The optional test against the real YouTube API (spec/05, E4b): never in CI. Runs only with the profile
 * `real-api`, a short video file (`-Dstfu.real-api.video=...`) and the developer's Google client
 * (STFU_GOOGLE_CLIENT_ID and STFU_GOOGLE_CLIENT_SECRET, or `-Dstfu.google.client-file=...`).
 *
 * It signs in through the browser (the token stays in memory), uploads the video as private with a publish time,
 * reads it back and reports which fields the insert did not take (the evidence for SC16 (b)), runs the details
 * step with every field, checks that YouTube then has them all, deletes the video and signs out again. It uses a
 * part of the Google project's daily quota.
 */
class RealYouTubeTest {

    private val clients = GoogleClientSource(System.getenv(), System.getProperty(GoogleClientSource.CLIENT_FILE_PROPERTY)?.let(Path::of))
    private val authorization = GoogleAuthorization.onTheNetwork(clients::lookup, InMemoryCredentialStore(), GoogleTimeouts())
    private val port = GoogleUploadPort(authorization, Executor(Runnable::run))

    /** Every field differs from YouTube's defaults, so a field the insert ignores shows. */
    private val details = VideoDetails(
        title = "stfu-ok real API test ${Instant.now().truncatedTo(ChronoUnit.SECONDS)}",
        description = "Uploaded by the stfu-ok real API test; it deletes this video when it ends.",
        tags = listOf("stfu-ok", "test"),
        category = "22",
        language = "en",
        license = License.CREATIVE_COMMONS,
        privacy = Privacy.PRIVATE,
        publishAt = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS),
        embeddable = false,
        publicStats = false,
        notifySubscribers = false,
        madeForKids = false,
    )

    @Test
    fun anUploadAndAllItsDetailsReachYouTube() {
        val file = Path.of(System.getProperty("stfu.real-api.video") ?: fail("set -Dstfu.real-api.video to a short video file"))
        if (!Files.isRegularFile(file)) fail("$file is not a file")
        val account = AccountId(signIn().id)
        try {
            val inserted = run(StepRequest(account, UploadStep.VIDEO, file.toString(), null, details))
            val videoId = (inserted as? StepOutcome.Succeeded)?.videoId ?: fail("the upload ended with $inserted")
            try {
                report(differences(read(account, videoId)))
                val changed = run(StepRequest(account, UploadStep.DETAILS, file.toString(), videoId, details, changedDetails = DetailField.entries.toSet()))
                assertEquals(StepOutcome.Succeeded(), changed)
                assertEquals(emptyMap(), differences(read(account, videoId)), "fields YouTube does not have after the details step")
            } finally {
                call(account) { it.videos().delete(videoId).execute() }
                println("Deleted the test video $videoId.")
            }
        } finally {
            authorization.signOut(account)
        }
    }

    /** The user consents in the browser; the token is kept in memory only. */
    private fun signIn(): SignedInChannel {
        val outcome = CompletableFuture<SignInOutcome>()
        val start = authorization.start(SignInKind.CHANNEL) { outcome.complete(it) }
        val address = (start as? SignInStart.Started)?.authorizationUrl ?: fail("the sign-in did not start: $start")
        println("Sign in with the test channel (within 5 minutes): $address")
        runCatching { Desktop.getDesktop().browse(URI(address)) }
        val result = outcome.get(5, TimeUnit.MINUTES)
        val authorized = result as? SignInOutcome.ChannelAuthorized ?: fail("the sign-in ended with $result")
        authorization.keep(authorized.grant)
        println("Signed in: ${authorized.channel.title}")
        return authorized.channel
    }

    private fun run(request: StepRequest): StepOutcome {
        val result = CompletableFuture<StepOutcome>()
        port.start(
            request,
            object : StepListener {
                override fun progress(progress: UploadProgress) = println("${request.step}: ${progress.confirmedBytes} bytes confirmed")

                override fun finished(outcome: StepOutcome) {
                    println("${request.step}: $outcome")
                    result.complete(outcome)
                }
            },
        )
        return result.get(30, TimeUnit.MINUTES)
    }

    private fun read(account: AccountId, videoId: String): Video =
        call(account) { it.videos().list(listOf("snippet", "status")).setId(listOf(videoId)).execute().items.single() }

    private fun <T> call(account: AccountId, call: (YouTube) -> T): T =
        when (val result = authorization.withYouTube(account, call)) {
            is GoogleCall.Done -> result.value
            else -> fail("the YouTube call ended with $result")
        }

    /** The fields whose value on YouTube is not the one sent, with both values. */
    private fun differences(video: Video): Map<DetailField, String> {
        val snippet = video.snippet
        val status = video.status
        val sentAndFound = mapOf(
            DetailField.TITLE to (details.title to snippet.title),
            DetailField.DESCRIPTION to (details.description to snippet.description),
            DetailField.TAGS to (details.tags to snippet.tags),
            DetailField.CATEGORY to (details.category to snippet.categoryId),
            DetailField.LANGUAGE to ("en/en" to "${snippet.defaultLanguage}/${snippet.defaultAudioLanguage}".lowercase()),
            DetailField.LICENSE to ("creativeCommon" to status.license),
            DetailField.PRIVACY to ("private" to status.privacyStatus),
            DetailField.PUBLISH_AT to (details.publishAt to status.publishAt?.let { Instant.ofEpochMilli(it.value) }),
            DetailField.EMBEDDABLE to (details.embeddable to status.embeddable),
            DetailField.PUBLIC_STATS to (details.publicStats to status.publicStatsViewable),
            DetailField.MADE_FOR_KIDS to (details.madeForKids to status.selfDeclaredMadeForKids),
        )
        return sentAndFound.filterValues { (sent, found) -> sent != found }
            .mapValues { (_, values) -> "sent ${values.first}, YouTube has ${values.second}" }
    }

    /** SC16 (b): what the insert alone did not set; also written to target/real-api/insert-report.txt. */
    private fun report(ignored: Map<DetailField, String>) {
        val text = if (ignored.isEmpty()) {
            "The insert set every field.\n"
        } else {
            "Fields the insert did not set:\n" + ignored.entries.joinToString("") { (field, values) -> "- $field: $values\n" }
        }
        print(text)
        Files.writeString(Path.of("target", "real-api", "insert-report.txt"), text)
    }
}
