package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.script.api.ScriptEnvironment
import java.io.File
import java.io.IOException
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.jar.JarFile
import kotlin.script.experimental.api.ResultValue
import kotlin.script.experimental.api.ResultWithDiagnostics
import kotlin.script.experimental.api.ScriptEvaluationConfiguration
import kotlin.script.experimental.jvm.K2ReplEvaluator
import kotlin.script.experimental.jvm.baseClassLoader
import kotlin.script.experimental.jvm.jvm

/** Runs template scripts with the Kotlin K2 REPL compiler, one REPL session per video (DEC Q83, SC13). */
class KotlinScriptPort internal constructor(
    timeout: Duration,
    private val newCompiler: (extraJars: List<File>) -> SnippetCompiler,
    cacheLimit: Int = 1000,
    private val jarFolder: Path = Path.of(""),
    private val log: System.Logger = System.getLogger(KotlinScriptPort::class.java.name),
    private val jarCopies: Path = jarFolder.resolve("script-jars"),
    private val timer: RunTimer = RunTimer.REAL,
) : ScriptPort {

    /** Relative extra JAR paths are resolved against [jarFolder] (DEC Q87); [timeout] applies to each run, compiling included (DEC Q84). */
    constructor(
        jarFolder: Path,
        timeout: Duration = Duration.ofSeconds(10),
        log: System.Logger = System.getLogger(KotlinScriptPort::class.java.name),
        jarCopies: Path = jarFolder.resolve("script-jars"),
    ) : this(timeout, ::K2SnippetCompiler, jarFolder = jarFolder, log = log, jarCopies = jarCopies)

    private val timeout = atLeastMinimum(timeout, log)

    /**
     * Compiled snippets by the JARs and the chain of code they end: the same chain compiles to the same snippet. In memory only,
     * at most [cacheLimit] chains, the least recently used one goes first.
     */
    private val cache = object : LinkedHashMap<CacheKey, CompiledSnippet>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, CompiledSnippet>) = size > cacheLimit
    }

    /** The same code compiles differently against other JARs, or against a JAR that changed (DEC Q87). */
    private data class CacheKey(val jars: List<JarStamp>, val chain: List<String>)

    private data class JarStamp(val file: File, val size: Long, val modified: Long) {
        constructor(file: File) : this(file, file.length(), file.lastModified())
    }

    init {
        removeEarlierCopies()
    }

    override fun open(context: ScriptContext): ScriptSession = Session(context)

    /** Best effort: a copy another process still holds (Windows) stays until a later start. */
    private fun removeEarlierCopies() {
        if (!Files.isDirectory(jarCopies)) return
        Files.walk(jarCopies).use { paths ->
            paths.sorted(Comparator.reverseOrder()).filter { it != jarCopies }.forEach { runCatching { Files.delete(it) } }
        }
    }

    /**
     * A private copy of a listed JAR, one per version (path, size and modification time), made once and then reused.
     * The Kotlin compiler keeps the JARs of its classpath mapped as long as the JVM runs; on Windows that locks them.
     */
    private fun copyOf(stamp: JarStamp): File {
        val version = HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest("${stamp.file}|${stamp.size}|${stamp.modified}".toByteArray()),
        ).take(32)
        val copy = jarCopies.resolve(version).resolve(stamp.file.name)
        if (!Files.isRegularFile(copy)) {
            Files.createDirectories(copy.parent)
            val temporary = Files.createTempFile(copy.parent, stamp.file.name, ".tmp")
            try {
                Files.copy(stamp.file.toPath(), temporary, StandardCopyOption.REPLACE_EXISTING)
                Files.move(temporary, copy, StandardCopyOption.ATOMIC_MOVE)
            } finally {
                Files.deleteIfExists(temporary)
            }
        }
        return copy.toFile()
    }

    private inner class Session(private val context: ScriptContext) : ScriptSession {
        /** One daemon thread per session; a script that ignores interruption cannot keep the app from ending (Q84). */
        private val worker = Executors.newSingleThreadExecutor { task -> Thread(task, "script-session").apply { isDaemon = true } }
        private val jars = context.extraJars.map { jarFolder.resolve(it).toAbsolutePath().normalize().toFile() }.filter { jar ->
            isReadableJar(jar).also { readable ->
                if (!readable) {
                    log.log(
                        System.Logger.Level.WARNING,
                        "Extra JAR {0} of template {1} skipped: no readable JAR file",
                        jar,
                        context.constants["template"],
                    )
                }
            }
        }
        /** Compiler and class loader see only copies: Windows cannot replace a JAR they hold open or mapped. */
        private val copied = jars.map(::JarStamp).mapNotNull { stamp ->
            try {
                stamp to copyOf(stamp)
            } catch (failure: IOException) {
                log.log(
                    System.Logger.Level.WARNING,
                    "Extra JAR {0} of template {1} skipped: it cannot be copied to {2} ({3})",
                    stamp.file,
                    context.constants["template"],
                    jarCopies,
                    failure.toString(),
                )
                null
            }
        }
        private val jarStamps = copied.map { it.first }
        private val copies = copied.map { it.second }
        private val compiler = lazy { newCompiler(copies) }

        /** The listed JARs' classes for the compiled code (DEC QL2). */
        private val jarLoader = URLClassLoader(
            copies.map { it.toURI().toURL() }.toTypedArray(),
            ScriptParentClassLoader(KotlinScriptPort::class.java.classLoader),
        )
        private val evaluation = ScriptEvaluationConfiguration { jvm { baseClassLoader(jarLoader) } }

        /** The code compiled without error in this session, in order; its compiler has seen [compiledByOwnCompiler]. */
        private val chain = mutableListOf<String>()
        private var compiledByOwnCompiler = 0
        private val evaluator = K2ReplEvaluator()
        private var constantsDefined = false
        private var timedOut = false
        private var closed = false

        override fun run(code: String): ScriptOutcome {
            if (closed) return ScriptOutcome.RuntimeError("the script session is closed")
            if (timedOut) return ScriptOutcome.RuntimeError("an earlier script of this video timed out")
            val running = worker.submit<ScriptOutcome> {
                if (!constantsDefined) {
                    constantsDefined = true
                    evaluate(StfuScriptDefinition.constantDefinitions(context.constants.keys))
                }
                evaluate(code)
            }
            return timer.await(running, timeout) ?: stop(running)
        }

        /** Q84: the thread is interrupted and left; the session is spoiled. */
        private fun stop(running: Future<ScriptOutcome>): ScriptOutcome {
            running.cancel(true)
            timedOut = true
            return ScriptOutcome.TimedOut
        }

        private fun evaluate(code: String): ScriptOutcome = ScriptEnvironment.withConstants(context.constants) {
            val compiled = when (val snippet = compileNext(code)) {
                is CompiledSnippet.Snippet -> snippet.linked
                is CompiledSnippet.Error -> return@withConstants ScriptOutcome.CompileError(snippet.reason)
            }
            val evaluated = when (val result = blocking { evaluator.eval(compiled, evaluation) }) {
                is ResultWithDiagnostics.Success -> result.value
                is ResultWithDiagnostics.Failure -> return@withConstants ScriptOutcome.RuntimeError(reason(result.reports))
            }
            when (val result = evaluated.get().result) {
                is ResultValue.Error -> ScriptOutcome.RuntimeError(result.error.toString())
                is ResultValue.Value -> runCatching { ScriptOutcome.Value(result.value?.toString() ?: "") }
                    .getOrElse { ScriptOutcome.RuntimeError(it.toString()) }
                else -> ScriptOutcome.Value("")
            }
        }

        /**
         * The snippet for [code] after this session's chain: from the cache, else from the session's own compiler,
         * which first catches up with the code that came from the cache, so later code sees it.
         */
        private fun compileNext(code: String): CompiledSnippet {
            val key = CacheKey(jarStamps, chain + code)
            val snippet = synchronized(cache) { cache[key] } ?: compileWithOwnCompiler(code).also { synchronized(cache) { cache[key] = it } }
            if (snippet is CompiledSnippet.Snippet) chain += code
            return snippet
        }

        private fun compileWithOwnCompiler(code: String): CompiledSnippet {
            val own = compiler.value
            chain.drop(compiledByOwnCompiler).forEach { own.compile(it) }
            return own.compile(code).also { compiledByOwnCompiler = chain.size + if (it is CompiledSnippet.Snippet) 1 else 0 }
        }

        override fun close() {
            if (closed) return
            closed = true
            worker.shutdownNow()
            jarLoader.close()
            if (compiler.isInitialized()) compiler.value.close()
        }
    }
}

private fun isReadableJar(file: File): Boolean = file.isFile && runCatching { JarFile(file).close() }.isSuccess

private val MINIMUM_TIMEOUT: Duration = Duration.ofSeconds(1)

/** DEC Q84: at least 1 s; a lower value is replaced by the minimum and logged, like the bandwidth limit (Q41). */
private fun atLeastMinimum(timeout: Duration, log: System.Logger): Duration {
    if (timeout >= MINIMUM_TIMEOUT) return timeout
    log.log(System.Logger.Level.WARNING, "Script timeout {0} is below the minimum {1}; using {1}", timeout, MINIMUM_TIMEOUT)
    return MINIMUM_TIMEOUT
}
