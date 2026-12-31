package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.AccountRepository

class InMemoryAccountRepositoryTest : AccountRepositoryContract() {
    override fun createRepository(): AccountRepository = InMemoryAccountRepository()
}
