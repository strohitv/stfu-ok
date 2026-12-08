package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Privacy
import kotlin.test.Test
import kotlin.test.assertEquals

/** The template model of the old app (analysis/06 1.1), data only. */
class TemplateTest {

    @Test
    fun privacyAndLicenseValuesAreStable() {
        assertEquals(listOf("PRIVATE", "UNLISTED", "PUBLIC"), Privacy.entries.map { it.name })
        assertEquals(listOf("YOUTUBE", "CREATIVE_COMMONS"), License.entries.map { it.name })
    }
}
