package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.QueueRepository

class InMemoryQueueRepositoryTest : QueueRepositoryContract() {
    override fun createRepository(): QueueRepository = InMemoryQueueRepository()
}
