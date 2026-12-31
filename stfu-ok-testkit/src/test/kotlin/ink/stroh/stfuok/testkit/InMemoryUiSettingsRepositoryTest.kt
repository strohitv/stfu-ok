package ink.stroh.stfuok.testkit

class InMemoryUiSettingsRepositoryTest : UiSettingsRepositoryContract() {
    override fun createRepository() = InMemoryUiSettingsRepository()
}
