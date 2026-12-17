package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Benachrichtigungen verwalten" (old W6 tab, DEC Q194-Q196): four events in the old order, plain flags only. */
class NotificationSettingsModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val model = NotificationSettingsModel(messages)

    @Test
    fun theFlagsAndTheReceiverAreFilledAndGivenBack() {
        model.fill(listOf(false, false, true, true), listOf(true, false, false, true), "ich@example.org", mailLogin = true)
        val filled = listOf(model.desktop.map { it.get() }, model.mail.map { it.get() }, model.receiver.get())

        model.desktop[0].set(true)
        model.mail[3].set(false)
        model.receiver.set("du@example.org")

        assertEquals(
            listOf("Neues Video gefunden:", "Video-Upload begonnen:", "Video erfolgreich hochgeladen:", "Video-Upload mit Fehler abgebrochen:"),
            model.events,
        )
        assertEquals(listOf(listOf(false, false, true, true), listOf(true, false, false, true), "ich@example.org"), filled)
        assertEquals(listOf(listOf(true, false, true, true), listOf(true, false, false, false), "du@example.org"), listOf(model.desktopFlags(), model.mailFlags(), model.receiver.get()))
    }

    /** DEC Q194, TemplateForm.cs:76-101: without the mail login the mail parts are disabled with a hint; stored mail flags stay. */
    @Test
    fun withoutTheMailLoginTheMailPartsAreDisabledButKept() {
        model.fill(listOf(false, false, true, true), listOf(true, false, false, true), "ich@example.org", mailLogin = false)
        val without = listOf(model.mailEnabled.get(), model.mailFlags(), model.receiver.get())
        model.fill(listOf(false, false, true, true), listOf(true, false, false, true), "ich@example.org", mailLogin = true)

        assertEquals(listOf(false, listOf(true, false, false, true), "ich@example.org"), without)
        assertEquals(true, model.mailEnabled.get())
        assertEquals(
            "Wenn du mit dem Uploader Mails verschicken möchtest, melde dich unter Verwalten > Mailversand > Anmelden mit Google an.",
            model.mailHint,
        )
    }
}
