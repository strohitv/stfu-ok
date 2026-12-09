package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Version
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q61: versions follow Semantic Versioning, with an optional leading "v". */
class VersionTest {

    @Test
    fun versionsAreParsedWithOptionalVPreReleaseAndBuild() {
        assertEquals(
            listOf(Version(1, 2, 3), Version(1, 2, 3), Version(0, 8, 0, listOf("beta", "2")), Version(2, 0, 0)),
            listOf("1.2.3", "v1.2.3", "0.8.0-beta.2", "2.0.0+build.7").map(Version::parse),
        )
        assertEquals(
            List(7) { null },
            listOf("1.2", "1.2.3.4", "01.2.3", "1.2.3-", "1.2.3-01", "V1.2.3", "release-1").map(Version::parse),
        )
    }
}
