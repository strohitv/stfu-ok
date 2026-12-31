package ink.stroh.stfuok.adapter.ui.account

import java.net.URI
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC O5: the system browser opens the address off the calling thread; any failure reaches the caller. */
class SystemBrowserTest {
    private val opened = mutableListOf<String>()
    private val ran = mutableListOf<String>()
    private val worker = Executor { ran += "worker"; it.run() }

    @Test
    fun theAddressIsOpenedOnTheWorker() {
        var failed = 0

        SystemBrowser({ opened += it.toString() }, worker).open("https://www.youtube.com/channel/UC1") { failed++ }

        assertEquals(listOf("https://www.youtube.com/channel/UC1"), opened)
        assertEquals(listOf("worker"), ran)
        assertEquals(0, failed)
    }

    /** No desktop support (UnsupportedOperationException), a browser error, or an invalid address. */
    @Test
    fun aFailureIsReported() {
        var failed = 0
        val unsupported = SystemBrowser({ _: URI -> throw UnsupportedOperationException("no desktop") }, worker)

        unsupported.open("https://www.youtube.com/") { failed++ }
        SystemBrowser({ opened += it.toString() }, worker).open("not an address with spaces") { failed++ }

        assertEquals(2, failed)
        assertEquals(emptyList(), opened)
    }
}
