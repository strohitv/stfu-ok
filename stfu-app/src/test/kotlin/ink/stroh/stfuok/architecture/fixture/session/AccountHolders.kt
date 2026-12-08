package ink.stroh.stfuok.architecture.fixture.session

import java.util.concurrent.atomic.AtomicReference

/** Fixture: a static holder of the current account (an id class erases to String). */
object CurrentAccount {
    var value: String? = null
}

/** Fixture: a static holder of the signed-in account. */
object ActiveSession {
    val user = AtomicReference<FixtureAccount>()
}
