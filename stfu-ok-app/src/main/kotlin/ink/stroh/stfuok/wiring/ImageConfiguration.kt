package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.image.ImageIoThumbnailPreview
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Thumbnail previews for the views (F) and mails (E7) (SC2, DEC Q105). */
@Configuration(proxyBeanMethods = false)
class ImageConfiguration {

    @Bean
    fun thumbnailPreviewPort(): ThumbnailPreviewPort = ImageIoThumbnailPreview()
}
