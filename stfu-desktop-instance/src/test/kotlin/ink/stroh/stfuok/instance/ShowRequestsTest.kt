package ink.stroh.stfuok.instance

import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q229: a "show" that arrives before the window exists is kept until it does. */
class ShowRequestsTest {
    @Test
    fun anEarlyShowIsDeliveredWhenTheWindowArrives() {
        val requests = ShowRequests()
        val shown = mutableListOf<String>()

        requests.show()
        requests.bind { shown += "window" }
        requests.show()

        assertEquals(listOf("window", "window"), shown)
    }
}
