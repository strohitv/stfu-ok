package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.filesystem.NioFileSystem
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** The real file system on java.nio, which the AutoUploader scans and polls and the move after upload uses (DEC Q113). */
@Configuration(proxyBeanMethods = false)
class FileSystemConfiguration {

    @Bean
    fun nioFileSystem(): NioFileSystem = NioFileSystem()
}
