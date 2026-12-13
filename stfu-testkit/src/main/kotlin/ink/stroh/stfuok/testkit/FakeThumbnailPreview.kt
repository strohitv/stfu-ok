package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort

/** Gives the preview bytes set for a file, null for every other file; records the requests. */
class FakeThumbnailPreview(private val previews: Map<String, ByteArray> = emptyMap()) : ThumbnailPreviewPort {
    data class Request(val file: String, val width: Int, val height: Int)

    val requests = mutableListOf<Request>()

    override fun preview(file: String, width: Int, height: Int): ByteArray? {
        requests += Request(file, width, height)
        return previews[file]
    }
}
