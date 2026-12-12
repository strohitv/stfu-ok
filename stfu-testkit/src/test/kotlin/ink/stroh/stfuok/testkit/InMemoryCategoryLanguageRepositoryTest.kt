package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository

class InMemoryCategoryLanguageRepositoryTest : CategoryLanguageRepositoryContract() {
    override fun createRepository(): CategoryLanguageRepository = InMemoryCategoryLanguageRepository()
}
