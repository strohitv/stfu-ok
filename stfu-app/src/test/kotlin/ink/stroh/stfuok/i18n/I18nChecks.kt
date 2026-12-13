package ink.stroh.stfuok.i18n

/**
 * Text-level checks for i18n (spec/12): keys in FXML, FXML texts that are no keys, keys in source code, and the keys
 * of another language against the base. Source code is read as text: a key that is built at run time (for example
 * "desktop.$event.title") is not seen and stays with the tests of its adapter.
 */
object I18nChecks {
    data class Mismatch(val missing: Set<String>, val extra: Set<String>)

    private val keyAttribute = Regex("""\w+="%([^"]+)"""")
    private val textAttribute = Regex("""\b(text|promptText|title|accessibleText|accessibleHelp|headerText|contentText)="([^"]*)"""")
    private val keyLiteral = Regex(""""([a-z][a-zA-Z0-9]*(?:\.[a-zA-Z0-9]+)+)"""")

    private val fileExtensions = setOf("properties", "yaml", "yml", "json", "xml", "fxml", "html", "sql", "db", "txt", "log", "sh", "ps1")

    fun keysInFxml(fxml: String): Set<String> = keyAttribute.findAll(fxml).map { it.groupValues[1] }.toSet()

    /** Text attributes whose value is neither empty, a %key nor a ${binding}. */
    fun textsWithoutKey(fxml: String): List<String> = textAttribute.findAll(fxml)
        .filter { val value = it.groupValues[2]; value.isNotEmpty() && !value.startsWith("%") && !value.startsWith("$") }
        .map { it.value }
        .toList()

    /**
     * String literals shaped like a key ("view.element"), not file names; with [prefixes], only those whose first part
     * is one of them.
     */
    fun keysInSource(source: String, prefixes: Set<String>?): Set<String> = keyLiteral.findAll(source)
        .map { it.groupValues[1] }
        .filter { prefixes == null || it.substringBefore('.') in prefixes }
        .filter { it.substringAfterLast('.') !in fileExtensions }
        .toSet()

    fun languageMismatch(base: Set<String>, other: Set<String>) = Mismatch(base - other, other - base)
}
