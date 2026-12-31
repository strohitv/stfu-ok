package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notification part of the template window and later of the video editor (DEC Q194-Q196). */
class NotificationSettingsEditorTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)

    @Test
    fun fourEventRowsFollowTheModelBothWays() {
        val model = NotificationSettingsModel(messages)
        val shown = FxThread.run {
            val editor = NotificationSettingsEditor(messages.bundle).also { it.bind(model) }
            model.fill(listOf(false, false, true, true), listOf(true, false, false, false), "ich@example.org", mailLogin = false)
            val rows = editor.rows.map { row -> "${row.event.text} ${row.desktop.text}=${row.desktop.isSelected} ${row.mail.text}=${row.mail.isSelected}/${row.mail.isDisable}" }
            val off = listOf(editor.receiver.text, editor.receiver.isDisable, editor.mailHint.isVisible, editor.mailHint.text.isNotEmpty())
            model.fill(listOf(false, false, true, true), listOf(true, false, false, false), "ich@example.org", mailLogin = true)
            editor.rows[0].desktop.isSelected = true
            editor.rows[1].mail.isSelected = true
            editor.receiver.text = "du@example.org"
            listOf(editor.title.text, rows, off, listOf(editor.mailHint.isVisible, model.desktopFlags(), model.mailFlags(), model.receiver.get()))
        }

        assertEquals(
            listOf(
                "Benachrichtigungen verwalten:",
                listOf(
                    "Neues Video gefunden: Desktop-Benachrichtigung=false E-Mail-Benachrichtigung=true/true",
                    "Video-Upload begonnen: Desktop-Benachrichtigung=false E-Mail-Benachrichtigung=false/true",
                    "Video erfolgreich hochgeladen: Desktop-Benachrichtigung=true E-Mail-Benachrichtigung=false/true",
                    "Video-Upload mit Fehler abgebrochen: Desktop-Benachrichtigung=true E-Mail-Benachrichtigung=false/true",
                ),
                listOf("ich@example.org", true, true, true),
                listOf(false, listOf(true, false, true, true), listOf(true, true, false, false), "du@example.org"),
            ),
            shown,
        )
    }
}
