package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ArchiveRepository

class InMemoryArchiveRepositoryTest : ArchiveRepositoryContract() {
    override fun createRepository(): ArchiveRepository = InMemoryArchiveRepository()
}
