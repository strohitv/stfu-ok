package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.script.api.ScriptEnvironment

/**
 * The parent of every script's classes (DEC Q7, spec/06 rule 10): the JDK, the Kotlin standard library and the script
 * API come through, nothing else of the app. This hides the app's classes; it is no sandbox (README "Scripts").
 */
internal class ScriptParentClassLoader(private val app: ClassLoader) : ClassLoader("stfu-ok-scripts", getPlatformClassLoader()) {

    override fun loadClass(name: String, resolve: Boolean): Class<*> =
        if (VISIBLE.any(name::startsWith)) app.loadClass(name) else super.loadClass(name, resolve)

    private companion object {
        val VISIBLE = listOf("kotlin.", "${ScriptEnvironment::class.java.packageName}.")
    }
}
