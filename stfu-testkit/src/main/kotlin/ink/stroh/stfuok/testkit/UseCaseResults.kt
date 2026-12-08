package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.fail

/** The value of a successful result; fails the test for any other result. */
fun <T> UseCaseResult<T>.orFail(): T = when (this) {
    is UseCaseResult.Success -> value
    is UseCaseResult.Failure -> fail("use case failed: $error")
}
