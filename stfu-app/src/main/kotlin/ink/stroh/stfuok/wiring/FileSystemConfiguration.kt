package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.adapter.filesystem.NioFileSystem
import ink.stroh.stfuok.adapter.filesystem.watch.NativeDirectoryChangeSource
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.util.concurrent.ExecutorService

/**
 * The real file system on java.nio, which the AutoUploader scans and polls and the move after upload uses (DEC Q113),
 * and the native directory monitoring of this OS, whose signals run on the core executor (DEC Q31h, F4, F7).
 */
@Configuration(proxyBeanMethods = false)
class FileSystemConfiguration {

    @Bean
    fun nioFileSystem(): NioFileSystem = NioFileSystem()

    /** Closed at shutdown: ends its thread and releases the native watches (spec/07 Lifecycle). */
    @Bean(destroyMethod = "close")
    fun nativeDirectoryChangeSource(@Qualifier("coreExecutor") coreExecutor: ExecutorService): NativeDirectoryChangeSource =
        NativeDirectoryChangeSource.forOs(System.getProperty("os.name"), coreExecutor).also {
            System.getLogger(FileSystemConfiguration::class.java.name).log(System.Logger.Level.INFO, "Directory monitoring: {0}", it.mechanism)
        }
}
