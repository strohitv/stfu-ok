package ink.stroh.stfuok.playlistservice.control

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q316 (a): where the service JAR is: the one the settings name, else "stfu-ok-playlistservice.jar" next to the
 * program's own JAR (the release name of Q298; packaging comes in G and PS10). Only existing files count.
 */
object ServiceJar {
    const val NAME = "stfu-ok-playlistservice.jar"

    fun find(setting: Path?, ownJar: Path?): Path? =
        setting?.takeIf(Files::isRegularFile)
            ?: ownJar?.resolveSibling(NAME)?.takeIf(Files::isRegularFile)

    /**
     * The JAR this program runs from, or null when it runs from classes (tests, the IDE): with java -jar the class
     * path is that JAR; else the [codeSource] when it is a JAR (inside a Spring Boot JAR it has no file name).
     */
    fun own(
        classPath: String = System.getProperty("java.class.path").orEmpty(),
        codeSource: () -> Path? = { runCatching { Path.of(ServiceJar::class.java.protectionDomain.codeSource.location.toURI()) }.getOrNull() },
    ): Path? = classPath.takeIf { it.endsWith(".jar") && File.pathSeparator !in it }?.let(Path::of)?.takeIf(Files::isRegularFile)?.toAbsolutePath()
        ?: codeSource()?.takeIf { it.fileName?.toString()?.endsWith(".jar") == true }
}
