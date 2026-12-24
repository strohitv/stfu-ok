package ink.stroh.stfuok.playlistservice.client

import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import org.junit.jupiter.api.AfterEach
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS6 items 18-20, P2: requests and answers in the shared API types (PS5 P11). */
class AnswersTest {
    private val identity = TestTls.selfSigned("localhost")
    private val stub = HttpsStub(identity)
    private val client = HttpPlaylistServiceClient(PlaylistServiceConnection("localhost:${stub.port}", "key", identity.fingerprint), systemTrust = TestTls.Ca().trust())

    @AfterEach
    fun close() = stub.close()

    private val due = Instant.parse("2026-12-24T10:00:00Z")
    private val taskAnswer = """{"id":7,"channel":3,"videoId":"v","playlistId":"p","dueAt":"2026-12-24T10:00:00Z","state":"OPEN",""" +
        """"attempts":0,"version":1,"changedAt":"2026-12-24T09:00:00Z","videoTitle":null,"playlistTitle":"Musik","lastError":null,""" +
        """"notPublicSince":null,"temporaryFailures":0,"failingSince":null,"aFieldOfALaterVersion":true}"""

    @Test
    fun requestsAndAnswersAreTheSharedTypesWithIsoInstantsAndUnknownFieldsIgnored() {
        stub.answer("POST", "/api/v1/tasks", 201, taskAnswer)

        val created = client.createTask(TaskCreateJson(3, "https://youtu.be/v", "p", due))

        assertEquals(
            ClientResult.Success(
                TaskJson(7, 3, "v", "p", due, "OPEN", 0, 1, Instant.parse("2026-12-24T09:00:00Z"), null, "Musik", null, null, 0, null),
            ),
            created,
        )
        val sent = stub.keyedRequests.single()
        assertEquals("application/json", sent.contentType)
        assertEquals("""{"channel":3,"video":"https://youtu.be/v","playlist":"p","dueAt":"2026-12-24T10:00:00Z"}""", sent.body)
    }

    @Test
    fun aBodyThatIsNotTheExpectedJsonIsAnUnexpectedAnswer() {
        stub.answer("GET", "/api/v1/version", 200, "<html>a proxy page</html>")
        assertEquals(200, assertIs<ClientError.UnexpectedAnswer>(assertIs<ClientResult.Failure>(client.version()).error).status)

        stub.answer("GET", "/api/v1/version", 200, """{"version":"1"}""")
        assertIs<ClientError.UnexpectedAnswer>(assertIs<ClientResult.Failure>(client.version()).error)
    }

    @Test
    fun anErrorAnswerIsAServiceErrorWithItsCodeAndNoContentIsUnit() {
        stub.answer("DELETE", "/api/v1/tasks/7?version=2", 409, """{"code":"VERSION_CONFLICT","category":"CONFLICT","detail":"Task 7 changed"}""")
        assertEquals(ClientResult.Failure(ClientError.ServiceError(409, "VERSION_CONFLICT", "CONFLICT", "Task 7 changed")), client.deleteTask(7, 2))

        stub.answer("DELETE", "/api/v1/tasks/7?version=3", 204)
        assertEquals(ClientResult.Success(Unit), client.deleteTask(7, 3))
    }

    @Test
    fun theTaskFilterBecomesQueryParameters() {
        val query = "channel=3&state=OPEN&state=FAILED&text=Teil+1+%26+%C3%BC&from=2026-12-24T10%3A00%3A00Z" +
            "&to=2026-12-25T10%3A00%3A00Z&id=7&id=8&changedAfter=2026-12-24T09%3A00%3A00Z"
        stub.answer("GET", "/api/v1/tasks?$query", 200, "[$taskAnswer]")
        stub.answer("GET", "/api/v1/tasks", 200, "[]")

        val filter = TaskQuery(
            channel = 3, states = listOf("OPEN", "FAILED"), text = "Teil 1 & ü", from = due, to = Instant.parse("2026-12-25T10:00:00Z"),
            ids = listOf(7, 8), changedAfter = Instant.parse("2026-12-24T09:00:00Z"),
        )
        assertEquals(7L, assertIs<ClientResult.Success<List<TaskJson>>>(client.tasks(filter)).value.single().id)
        assertEquals(ClientResult.Success(emptyList()), client.tasks(TaskQuery()))
    }
}
