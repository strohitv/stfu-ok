package ink.stroh.stfuok.adapter.script

import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream
import javax.tools.ToolProvider

/** Builds small JARs for the tests: one class `extra.Greeting` whose `hello()` gives [greeting]. */
object TestJars {
    fun greeting(directory: Path, name: String, greeting: String): Path {
        val sources = Files.createDirectories(directory.resolve("$name-src/extra"))
        val source = Files.writeString(
            sources.resolve("Greeting.java"),
            "package extra; public class Greeting { public static String hello() { return \"$greeting\"; } }",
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
