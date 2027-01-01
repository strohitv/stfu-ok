package ink.stroh.stfuok.core.port.outbound

/** Outbound port: a small picture of a thumbnail for the views and mails (SC2, DEC Q105); never used for the upload. */
interface ThumbnailPreviewPort {
    /**
     * The image in [file], scaled to fit [width] x [height] with its aspect ratio kept and transparent margins, as PNG
     * bytes; null when the file is missing or no readable image (the view or mail shows its own placeholder).
     */
    fun preview(file: String, width: Int, height: Int): ByteArray?
}
