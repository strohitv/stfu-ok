package ink.stroh.stfuok.architecture

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage
import com.tngtech.archunit.core.domain.JavaField
import com.tngtech.archunit.core.domain.JavaFieldAccess
import com.tngtech.archunit.core.domain.JavaMethod
import com.tngtech.archunit.core.domain.JavaModifier
import com.tngtech.archunit.core.domain.PackageMatcher
import com.tngtech.archunit.lang.ArchCondition
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.ConditionEvents
import com.tngtech.archunit.lang.SimpleConditionEvent
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.RequiresPermission
import java.io.Console
import java.nio.file.WatchEvent
import java.nio.file.WatchKey
import java.nio.file.WatchService
import java.nio.file.Watchable

/**
 * The architecture rules, parameterized by the root package so that
 * ArchitectureRulesTest can prove each rule against fixtures.
 */
object ArchitectureRules {

    /** JDK parts that are adapter technology: UI (AWT), JDBC, directory watching. */
    private val jdkAdapterTechnology: DescribedPredicate<JavaClass> =
        resideInAnyPackage("java.awt..", "java.sql..")
            .or(belongToAnyOf(WatchService::class.java, WatchKey::class.java, WatchEvent::class.java, Watchable::class.java))
            .`as`("JDK adapter technology (AWT, JDBC, directory watching)")

    /**
     * The core (domain, use cases, ports) uses only itself, the JDK and the
     * Kotlin standard library, without the JDK parts that belong to adapters.
     * Everything else (Spring, JavaFX, Swing, YouTube, JDBC, file watching,
     * credential, console and scripting libraries) is forbidden.
     */
    fun coreIsFreeOfFrameworks(root: String): ArchRule =
        classes().that().resideInAPackage("$root.core..")
            .should().onlyDependOnClassesThat(
                resideInAnyPackage("$root.core..", "java..", "kotlin..", "org.jetbrains.annotations..")
                    .and(not(resideInAnyPackage("kotlin.script..")))
                    .and(not(jdkAdapterTechnology))
                    .`as`("the core itself, the JDK or the Kotlin standard library (no frameworks, no adapter technology)"),
            )

    /**
     * UI controllers (classes named *Controller outside the core) only use
     * inbound ports with the domain types those ports expose, view models and
     * UI classes. They never use use case implementations, outbound ports,
     * outbound adapters, domain internals or persistence classes. No
     * controller exists yet, so an empty set of controllers is allowed.
     */
    fun controllersUseOnlyInboundPortsAndViewModels(root: String): ArchRule =
        noClasses().that().haveSimpleNameEndingWith("Controller")
            .and().resideOutsideOfPackage("$root.core..")
            .should().dependOnClassesThat(
                resideInAnyPackage("$root.core.application..", "$root.core.port.outbound..")
                    .or(implementAnOutboundPort(root))
                    .or(domainInternals(root))
                    .or(persistence)
                    .`as`("use case implementations, outbound ports or adapters, domain internals or persistence classes"),
            )
            .allowEmptyShould(true)

    private val persistence: DescribedPredicate<JavaClass> = resideInAnyPackage(
        "java.sql..", "javax.sql..", "org.springframework.jdbc..", "org.flywaydb..", "org.sqlite..", "org.postgresql..",
    )

    private fun implementAnOutboundPort(root: String): DescribedPredicate<JavaClass> {
        val outboundPorts = PackageMatcher.of("$root.core.port.outbound..")
        return DescribedPredicate.describe("implement an outbound port") { type ->
            type.allRawInterfaces.any { outboundPorts.matches(it.packageName) }
        }
    }

    /** Domain classes that no inbound port class refers to. */
    private fun domainInternals(root: String): DescribedPredicate<JavaClass> {
        val domain = PackageMatcher.of("$root.core.domain..")
        val inboundPorts = PackageMatcher.of("$root.core.port.inbound..")
        return DescribedPredicate.describe("are domain internals") { type ->
            domain.matches(type.packageName) &&
                type.directDependenciesToSelf.none { inboundPorts.matches(it.originClass.packageName) }
        }
    }

    /**
     * Every method of an inbound port (an interface named *Port in
     * core.port.inbound) declares the permission it needs and takes the
     * caller context, so PermissionEnforcement can check it (spec/09 rule 9).
     */
    fun inboundPortMethodsRequireAPermission(root: String): ArchRule =
        methods().that().areDeclaredInClassesThat().resideInAPackage("$root.core.port.inbound..")
            .and().areDeclaredInClassesThat().areInterfaces()
            .and().areDeclaredInClassesThat().haveSimpleNameEndingWith("Port")
            .and().areNotStatic()
            .should().beAnnotatedWith(RequiresPermission::class.java)
            .andShould(takeTheCallerContext)

    private val takeTheCallerContext = ArchCondition.from<JavaMethod>(
        DescribedPredicate.describe("take the caller context") { method ->
            method.rawParameterTypes.any { it.isEquivalentTo(CallerContext::class.java) }
        },
    )

    /** Ports and the rest of the core use no JavaFX, Swing or AWT types (spec/09 rule 14). */
    fun noUiTypesInPortsAndCore(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root.core..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "javafx..", "com.sun.javafx..", "java.awt..", "javax.swing..", "org.fxmisc..",
            )

    /**
     * Ports and the rest of the core never use standard input, output or
     * error, the console types of the JDK and of Kotlin, or terminal
     * libraries (spec/10 rules 6 and 15).
     */
    fun noConsoleInPortsAndCore(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root.core..")
            .should().accessField(System::class.java, "in")
            .orShould().accessField(System::class.java, "out")
            .orShould().accessField(System::class.java, "err")
            .orShould().dependOnClassesThat(consoleTypes)

    private val consoleTypes: DescribedPredicate<JavaClass> =
        belongToAnyOf(Console::class.java)
            .or(JavaClass.Predicates.simpleName("ConsoleKt").and(resideInAnyPackage("kotlin.io")))
            .or(
                resideInAnyPackage(
                    "org.jline..", "jline..", "com.googlecode.lanterna..", "picocli..",
                    "com.github.ajalt..", "kotlinx.cli..", "org.fusesource.jansi..",
                ),
            )
            .`as`("console or terminal types")

    /**
     * Database technology (JDBC, Flyway, drivers) appears only in the persistence adapters (spec/11, DEC Q67) and in
     * the SQL helpers they share (PS3 P2).
     */
    fun persistenceTechnologyOnlyInThePersistenceAdapter(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root..")
            .and().resideOutsideOfPackages("$root..adapter.persistence..", "$root.jdbc..")
            .should().dependOnClassesThat(persistence.`as`("database technology"))

    /** PS3 P1: the playlist service is its own program; it uses neither stfu-ok-core nor stfu-ok's adapters. */
    fun playlistServiceIndependentOfStfuOk(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root.playlistservice..")
            .should().dependOnClassesThat().resideInAnyPackage("$root.core..", "$root.adapter..")

    /**
     * PS6 P1: the shared API types and the client (used by stfu-ok, the window and the control program) depend only
     * on themselves, the JDK, Kotlin and Jackson: no part of the service (core, app, adapters) and no Spring.
     */
    fun playlistServiceClientStandsAlone(root: String): ArchRule =
        classes().that().resideInAnyPackage("$root.playlistservice.api..", "$root.playlistservice.client..")
            .should().onlyDependOnClassesThat(
                resideInAnyPackage(
                    "$root.playlistservice.api..", "$root.playlistservice.client..",
                    "java..", "javax.net..", "javax.security..", "kotlin..", "org.jetbrains.annotations..", "tools.jackson..",
                ).`as`("the client module itself, the JDK, Kotlin or Jackson"),
            )
            .allowEmptyShould(true)

    /**
     * PS7a P1: the window (shown by stfu-ok and by the control program) talks to the service only through the client;
     * it uses no part of stfu-ok, no part of the service itself and no Spring.
     */
    fun playlistServiceWindowStandsAlone(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root.playlistservice.window..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "$root.core..", "$root.adapter..", "org.springframework..",
                *listOf("core", "app", "adapter", "testkit", "testapp").map { "$root.playlistservice.$it.." }.toTypedArray(),
            )
            .allowEmptyShould(true)

    /**
     * PS7b P11: inside stfu-ok (outside the playlist service's own packages) only the playlist service adapter and the
     * UI's window host use the PS6 client, its API types and the window; the wiring builds them.
     */
    fun playlistServiceClientOnlyInItsAdapters(root: String): ArchRule =
        noClasses().that().resideOutsideOfPackages(
            "$root.playlistservice..", "$root.adapter.playlistservice..", "$root.adapter.ui.playlistservice..", "$root.wiring..",
        )
            .should().dependOnClassesThat().resideInAnyPackage(
                "$root.playlistservice.api..", "$root.playlistservice.client..", "$root.playlistservice.window..", "$root.playlistservice.setup..",
            )
            .allowEmptyShould(true)

    /**
     * PS7c item 37: the control program ("STFU-OK Playlistservice") shows the window and talks to the service only
     * through the client; it uses no part of stfu-ok and no part of the service itself (core, app, adapters).
     */
    fun playlistServiceControlStandsAlone(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root.playlistservice.control..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "$root.core..", "$root.adapter..",
                *listOf("core", "app", "adapter", "testkit", "testapp").map { "$root.playlistservice.$it.." }.toTypedArray(),
            )
            .allowEmptyShould(true)

    /**
     * PS9 item 22 (DEC Q325 a): the service setup (used by the service, the control program and stfu-ok) uses the
     * client and the JDK only: no part of stfu-ok, of the service itself, of the window or of the control program.
     */
    fun playlistServiceSetupStandsAlone(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root.playlistservice.setup..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "$root.core..", "$root.adapter..", "org.springframework..",
                *listOf("core", "app", "adapter", "testkit", "testapp", "window", "control").map { "$root.playlistservice.$it.." }.toTypedArray(),
            )
            .allowEmptyShould(true)

    /**
     * PS7c item 37 (DEC Q313 a): the modules both programs share know neither stfu-ok nor the playlist service; KB3 test
     * 36: so do the window keys (stfu-ok-ui-keys); KB4 test 4: so does the tray (stfu-ok-desktop-tray).
     */
    val SHARED_PACKAGES = listOf("instance", "notifications", "folders", "ossecrets", "oauth", "jdbc", "keys", "tray")

    fun sharedModulesStandAlone(root: String): ArchRule =
        noClasses().that().resideInAnyPackage(*SHARED_PACKAGES.map { "$root.$it.." }.toTypedArray())
            .should().dependOnClassesThat().resideInAnyPackage("$root.core..", "$root.adapter..", "$root.playlistservice..")
            .allowEmptyShould(true)

    /** PS5 P1: Spring web, the servlet API and Tomcat appear only in the service app (DEC Q276). */
    fun webTypesOnlyInTheServiceApp(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root..")
            .and().resideOutsideOfPackage("$root.playlistservice.app..")
            .should().dependOnClassesThat().resideInAnyPackage(*WEB_LIBRARIES.toTypedArray())

    /** The headless parts of the playlist service (PS7a R2). */
    val SERVICE_PACKAGES = listOf("core", "app", "adapter", "api", "client", "testkit", "testapp")

    /** Packages of Spring web and MVC, Spring Boot's web support, the servlet API and Tomcat. */
    val WEB_LIBRARIES = listOf(
        "org.springframework.web..",
        "org.springframework.http..",
        "org.springframework.boot.web..",
        "org.springframework.boot.webmvc..",
        "org.springframework.boot.tomcat..",
        "jakarta.servlet..",
        "org.apache.catalina..",
        "org.apache.tomcat..",
    )

    /**
     * PS5 P1, DEC Q302: the playlist service is headless; it never uses JavaFX, AWT or Swing. PS7a R2: this covers
     * the service and what it shares with clients; the window (playlistservice.window) is the one desktop part.
     */
    fun playlistServiceWithoutDesktopUi(root: String): ArchRule =
        noClasses().that().resideInAnyPackage(*SERVICE_PACKAGES.map { "$root.playlistservice.$it.." }.toTypedArray())
            .should().dependOnClassesThat().resideInAnyPackage("javafx..", "java.awt..", "javax.swing..")

    /**
     * AC2c P7, DEC Q353 b: every window is a JavaFX Stage, because screen readers do not reach JavaFX content in a Swing
     * window; no class uses Swing or JavaFX's Swing embedding. AWT stays for the tray and the macOS Dock.
     */
    fun noSwing(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root..")
            .should().dependOnClassesThat().resideInAnyPackage("javax.swing..", "javafx.embed.swing..")

    /** The Kotlin compiler and scripting libraries appear only in the script adapter (spec/04 Scripting, DEC Q83). */
    fun scriptingOnlyInTheScriptAdapter(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root..")
            .and().resideOutsideOfPackage("$root.adapter.script..")
            .should().dependOnClassesThat().resideInAnyPackage("kotlin.script..", "org.jetbrains.kotlin..")

    /**
     * The OS keyring libraries appear only in the credential adapters (spec/06 rule 4, DEC Q88) and in the OS secret
     * storage they share (PS3 P3).
     */
    fun keyringLibrariesOnlyInTheCredentialAdapter(root: String): ArchRule =
        noClasses().that().resideInAPackage("$root..")
            .and().resideOutsideOfPackages("$root..adapter.credentials..", "$root.ossecrets..")
            .should().dependOnClassesThat().resideInAnyPackage("com.github.javakeyring..", "pt.davidafsilva.apple..")

    /** Packages of Google's YouTube, API client, HTTP client, OAuth client and auth libraries (spec/05, DEC Q94). */
    val GOOGLE_LIBRARIES = listOf("com.google.api.services..", "com.google.api.client..", "com.google.auth..")

    /**
     * Types of Google's client libraries appear only in the YouTube adapter,
     * that is in a package named youtube outside the core; ports, core and UI
     * never see them (spec/04, spec/05).
     */
    fun youTubeTypesOnlyInTheYouTubeAdapter(root: String, libraries: List<String> = GOOGLE_LIBRARIES): ArchRule =
        noClasses().that().resideInAPackage("$root..")
            .and().resideOutsideOfPackage("$root..youtube..")
            .should().dependOnClassesThat().resideInAnyPackage(*libraries.toTypedArray())

    /**
     * The current account is always passed explicitly, never kept in static
     * state (spec/06). A field holds an account when it can change (not
     * final, or an atomic reference or thread local) and its name, its
     * owner or its type mentions "account". The name matters because a
     * Kotlin value class such as AccountId erases to its underlying type.
     * Constants and stateless singletons are fine.
     */
    fun noStaticHolderOfTheCurrentAccount(root: String): ArchRule =
        noFields().that().areDeclaredInClassesThat().resideInAPackage("$root..")
            .and(holdAnAccount)
            .should().beStatic()
            .allowEmptyShould(true)

    private val holdAnAccount: DescribedPredicate<JavaField> =
        DescribedPredicate.describe("hold an account") { field ->
            val mutable = JavaModifier.FINAL !in field.modifiers ||
                field.rawType.isAssignableTo(ThreadLocal::class.java) ||
                field.rawType.packageName == "java.util.concurrent.atomic"
            val names = listOf(field.name, field.owner.simpleName) + field.type.allInvolvedRawTypes.map { it.simpleName }
            mutable && names.any { it.contains("account", ignoreCase = true) }
        }

    /**
     * Secrets never reach a log through toString: no toString method reads a
     * field or getter whose name suggests a secret, and the toString of a
     * value class named like a secret (for example AccessToken) does not read
     * its value. This catches Kotlin data classes, whose generated toString
     * prints every property. It cannot see secrets passed to a log call
     * directly; those need review and, later, a redacting secret type.
     */
    fun noSecretsInToString(root: String): ArchRule =
        methods().that().haveName("toString")
            .and().areDeclaredInClassesThat().resideInAPackage("$root..")
            .should(notReadSecrets)

    private val secretName = Regex("token|secret|password|passphrase|credential|apikey|accesskey|resumehandle", RegexOption.IGNORE_CASE)

    private val notReadSecrets = object : ArchCondition<JavaMethod>("not read secrets") {
        override fun check(method: JavaMethod, events: ConditionEvents) {
            val secretValueClass = method.owner.isAnnotatedWith("kotlin.jvm.JvmInline") &&
                secretName.containsMatchIn(method.owner.simpleName)
            method.fieldAccesses
                .filter { it.accessType == JavaFieldAccess.AccessType.GET }
                .filter { secretValueClass || secretName.containsMatchIn(it.target.name) }
                .forEach { events.add(SimpleConditionEvent.violated(method, "${method.fullName} reads secret ${it.target.fullName} in ${it.sourceCodeLocation}")) }
            method.methodCallsFromSelf
                .filter { it.target.name.startsWith("get") && secretName.containsMatchIn(it.target.name) }
                .forEach { events.add(SimpleConditionEvent.violated(method, "${method.fullName} calls secret getter ${it.target.fullName} in ${it.sourceCodeLocation}")) }
        }
    }
}
