package ink.stroh.stfuok.architecture.fixture.core.application

/** Fixture: a use case that prints to standard output. */
class PrintingUseCase {
    fun run() = println("done")
}

/** Fixture: a use case that writes to standard error. */
class ErrorWritingUseCase {
    fun run() = System.err.println("failed")
}

/** Fixture: a use case that reads standard input through the Kotlin console functions. */
class ReadingUseCase {
    fun run(): String? = readLine()
}

/** Fixture: a use case that uses the JDK console. */
class ConsoleUsingUseCase {
    fun run() = System.console()?.readPassword()
}
