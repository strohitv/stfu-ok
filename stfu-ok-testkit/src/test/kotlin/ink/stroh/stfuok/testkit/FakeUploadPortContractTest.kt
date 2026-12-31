package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.UploadPort

/** The fake upload port keeps the contract, driven by hand like the YouTube adapter is by YouTube. */
class FakeUploadPortContractTest : UploadPortContract() {

    private val port = FakeUploadPort()

    override fun createPort(): UploadPort = port

    override fun videoFile() = "/videos/contract.mp4"

    /** YouTube's session: it has half the file once the first part is confirmed; a step with its handle goes on from there. */
    override fun youTubeTakesTheUpload(whileRunning: () -> Unit) {
        if (port.running!!.resumeHandle != SESSION) port.progress(0, SESSION)
        port.progress(size / 2L, SESSION)
        whileRunning()
        if (port.running == null) return
        port.progress(size.toLong(), SESSION)
        port.finish(StepOutcome.Succeeded(videoId))
    }

    private companion object {
        const val SESSION = "fake-session"
    }
}
