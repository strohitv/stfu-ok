package ink.stroh.stfuok.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

/** The building blocks of the i18n quality checks (spec/12), on small inputs. */
class I18nChecksTest {
    private val fxml = """
        <VBox xmlns:fx="http://javafx.com/fxml/1">
            <Label text="%main.title"/>
            <TextField promptText="Suchen" text=""/>
            <Button text="${'$'}{controller.label}" accessibleText="%main.search"/>
            <Tooltip text="Hilfe"/>
        </VBox>
    """.trimIndent()

    @Test
    fun keysOfAnFxmlFile() {
        assertEquals(setOf("main.title", "main.search"), I18nChecks.keysInFxml(fxml))
    }

    @Test
    fun textAttributesThatAreNoKeys() {
        assertEquals(listOf("promptText=\"Suchen\"", "text=\"Hilfe\""), I18nChecks.textsWithoutKey(fxml))
    }

    @Test
    fun keysInSourceCodeWithAKnownPrefix() {
        val source = """text("main.title"); getString("id"); val host = "mail.example.org"; MAIN = "main.open.label""""

        assertEquals(setOf("main.title", "main.open.label"), I18nChecks.keysInSource(source, setOf("main")))
    }

    @Test
    fun keysInSourceCodeWithAnyPrefix() {
        assertEquals(setOf("error.x", "credentials.fileFallback"), I18nChecks.keysInSource("""A("error.x") B = "credentials.fileFallback" c = "Wort"""", null))
    }

    @Test
    fun fileNamesAreNoKeys() {
        assertEquals(setOf("database.unknownVendor"), I18nChecks.keysInSource(""""database.properties" "database.unknownVendor" "database.yaml"""", setOf("database")))
    }

    @Test
    fun missingAndExtraKeysOfAnotherLanguage() {
        val mismatch = I18nChecks.languageMismatch(setOf("a", "b", "c"), setOf("a", "c", "d"))

        assertEquals(setOf("b"), mismatch.missing)
        assertEquals(setOf("d"), mismatch.extra)
    }
}
