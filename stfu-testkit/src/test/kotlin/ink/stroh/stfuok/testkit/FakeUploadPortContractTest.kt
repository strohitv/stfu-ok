package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.UploadPort

/** The fake upload port keeps the contract, driven by hand like the YouTube adapter is by YouTube. */
class FakeUploadPortContractTest : UploadPortContract() {

    private val port = FakeUploadPort()

    override fun createPort(): UploadPort = port

    override fun videoFile() = "/videos/contract.mp4"

    override fun youTubeTakesTheUpload(whileRunning: () -> Unit) {
        port.progress(size / 2L)
        whileRunning()
        if (port.running == null) return
        port.progress(size.toLong())
        port.finish(StepOutcome.Succeeded(videoId))
    }
}
