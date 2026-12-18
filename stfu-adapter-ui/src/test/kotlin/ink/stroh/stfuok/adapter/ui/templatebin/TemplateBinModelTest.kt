package ink.stroh.stfuok.adapter.ui.templatebin

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.BinnedTemplate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Template-Papierkorb" (owner request, DEC Q175, Q237, Q238, Z4). Port calls on the core executor, properties on the JavaFX one. */
class TemplateBinModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }.apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val bin = FakeTemplateBinPort { where == "core" }.apply {
        binned += BinnedTemplate(TemplateId(2), "Vlog", Instant.parse("2026-12-18T09:30:00Z"))
        binned += BinnedTemplate(TemplateId(1), "LP", Instant.parse("2026-12-17T08:00:00Z"))
    }
    private val model = TemplateBinModel(accounts, bin, messages, ZoneId.of("Europe/Berlin"), marking("core"), marking("fx"))
    private val asked = mutableListOf<String>()
    private var answer = true
    private val errors = mutableListOf<String>()

    init {
        model.confirm = { text -> asked += text; answer }
        model.onError = { errors += "$where $it" }
    }

    private fun rows() = model.rows.map { "${it.name} | ${it.removed}" }

    @Test
    fun theBinIsListedAndATemplateRestored() {
        model.open()
        val listed = rows()

        model.restore(0)

        assertEquals(listOf("Vlog | 18.12.2026 10:30", "LP | 17.12.2026 09:00"), listed)
        assertEquals(listOf("LP | 17.12.2026 09:00"), rows())
        assertEquals(listOf("binned UC1", "restore 2", "binned UC1"), bin.calls)
    }

    /** DEC Q238: deleting for good and emptying ask first; "Nein" does nothing; a refusal shows its text. */
    @Test
    fun deletingAsksFirst() {
        model.open()
        answer = false
        model.deleteForever(0)
        model.emptyBin()
        answer = true
        bin.refusal = UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("2"))
        model.deleteForever(0)
        model.emptyBin()

        assertEquals(
            listOf(
                "Das Template \"Vlog\" wird endgültig gelöscht. Pfade, die es verwenden, nutzen danach das leere Standardtemplate. Fortfahren?",
                "Alle Templates im Papierkorb werden endgültig gelöscht. Pfade, die sie verwenden, nutzen danach das leere Standardtemplate. Fortfahren?",
            ),
            asked.take(2),
        )
        assertEquals(listOf("binned UC1", "deleteForever 2", "emptyBin UC1", "binned UC1"), bin.calls)
        assertEquals(listOf("fx ${messages.text("error.templateNotFound", "2")}"), errors)
        assertEquals(emptyList(), rows())
    }
}
