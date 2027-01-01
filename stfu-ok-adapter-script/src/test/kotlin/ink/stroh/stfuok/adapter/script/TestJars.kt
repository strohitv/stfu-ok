package ink.stroh.stfuok.adapter.script

import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream
import javax.tools.ToolProvider

/** Builds small JARs for the tests, each with one class `extra.Greeting`. */
object TestJars {
    /** `hello()` gives [greeting]. */
    fun greeting(directory: Path, name: String, greeting: String): Path =
        withBody(directory, name, "public static String hello() { return \"$greeting\"; }")

    fun withBody(directory: Path, name: String, body: String): Path {
        val sources = Files.createDirectories(directory.resolve("$name-src/extra"))
        val source = Files.writeString(
            sources.resolve("Greeting.java"),
            "package extra; public class Greeting { $body }",
        )
        val classes = Files.createDirectories(directory.resolve("$name-classes"))
        check(ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", classes.toString(), source.toString()) == 0)
        val jar = directory.resolve("$name.jar")
        JarOutputStream(Files.newOutputStream(jar)).use { out ->
            out.putNextEntry(JarEntry("extra/Greeting.class"))
            Files.copy(classes.resolve("extra/Greeting.class"), out)
            out.closeEntry()
        }
        return jar
    }
}
