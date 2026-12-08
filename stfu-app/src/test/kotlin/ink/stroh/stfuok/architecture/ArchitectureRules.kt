package ink.stroh.stfuok.architecture

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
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
}
