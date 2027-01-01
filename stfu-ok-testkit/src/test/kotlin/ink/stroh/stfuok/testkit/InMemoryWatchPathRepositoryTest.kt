package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

class InMemoryWatchPathRepositoryTest : WatchPathRepositoryContract() {
    override fun createRepository(): WatchPathRepository = InMemoryWatchPathRepository()
}
