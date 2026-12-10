package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.script.api.ScriptEnvironment
import java.io.File
import kotlin.script.experimental.api.ScriptCompilationConfiguration
import kotlin.script.experimental.api.defaultImports
import kotlin.script.experimental.jvm.jvm
import kotlin.script.experimental.jvm.updateClasspath

/**
 * The custom script definition of template scripts (spec/04 Scripting, ADD 1): what a script sees without imports and
 * what it is compiled against.
 */
internal object StfuScriptDefinition {

    /** The built-in functions and java.io and java.nio.file need no import (DEC Q85); [extraJars] join the classpath. */
    fun compilation(extraJars: List<File>) = ScriptCompilationConfiguration {
        defaultImports("${ScriptEnvironment::class.java.packageName}.*", "java.io.*", "java.nio.file.*")
        jvm { updateClasspath(listOf(locationOf(Unit::class.java), locationOf(ScriptEnvironment::class.java)) + extraJars) }
    }

    /** One value per constant, read from [ScriptEnvironment]: the code is the same for every video (DEC Q83). */
    fun constantDefinitions(names: Set<String>): String =
        names.sorted().joinToString("\n") { "val $it: String = ${ScriptEnvironment::class.qualifiedName}.constant(\"$it\")" }

    private fun locationOf(type: Class<*>): File = File(type.protectionDomain.codeSource.location.toURI())
}
