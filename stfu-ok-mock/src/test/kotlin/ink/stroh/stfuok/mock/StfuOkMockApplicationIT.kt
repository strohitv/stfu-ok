package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** CS7a1 test 10 (P3, P5, P9): the mock starts with its fakes, and nothing of Google's adapter is there. */
@SpringBootTest(classes = [StfuOkMockApplication::class])
class StfuOkMockApplicationIT {
    @Autowired
    lateinit var context: ApplicationContext

    @Test
    fun theSignInIsTheMocksAndTheCredentialsStayInMemory() {
        assertIs<InstantAuthorization>(context.getBean(AuthorizationPort::class.java))
        assertIs<InMemoryCredentialStore>(context.getBean(CredentialStore::class.java))
    }

    @Test
    fun noBeanOfGooglesAdapterIsThere() {
        assertEquals(
            emptyList(),
            context.beanDefinitionNames.filter { context.getType(it)?.packageName?.startsWith("ink.stroh.stfuok.adapter.youtube") == true },
        )
    }
}
