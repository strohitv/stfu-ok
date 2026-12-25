package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.instance.ShowRequests
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC X2: a second start's "show" brings the program's window back, also when it came before the window. */
class ControlWindowTest {
    private val calls = mutableListOf<String>()
    private val host = object : WindowHost {
        override fun show() { calls += "show" }
        override fun toFront() { calls += "toFront" }
        override fun hide() { calls += "hide" }
    }

    @Test
    fun aShowRequestBringsTheWindowBackEvenWhenItCameFirst() {
        val requests = ShowRequests()
        requests.show()

        ControlWindow(host, requests)
        requests.show()

        assertEquals(listOf("show", "toFront", "show", "toFront"), calls)
    }
}
