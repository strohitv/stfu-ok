package ink.stroh.stfuok.adapter.credentials

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The identity of the machine the tests run on: Linux files locally, the registry and ioreg in CI (DEC Q90, Q93). */
class MachineIdentityIT {

    @Test
    fun thisMachineHasAStableIdentityWithTheUserName() {
        val identity = MachineIdentity.ofThisMachine()

        assertTrue(identity.machineId.isNotBlank())
        assertEquals(System.getProperty("user.name"), identity.userName)
        assertEquals(identity, MachineIdentity.ofThisMachine())
    }
}
