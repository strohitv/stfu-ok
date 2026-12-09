package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.ScriptConstants
import kotlin.test.Test
import kotlin.test.assertEquals

class ScriptConstantsTest {

    /** analysis/06 1.3: the seven constants, with the dot in fileext (SC9). */
    @Test
    fun theConstantsDescribeTheFileAndTheTemplate() {
        assertEquals(
            mapOf(
                "file" to "/videos/Let's Play/Folge 12.mp4",
                "filename" to "Folge 12",
                "fileext" to ".mp4",
                "filenameext" to "Folge 12.mp4",
                "folder" to "/videos/Let's Play",
                "foldername" to "Let's Play",
                "template" to "LP",
            ),
            ScriptConstants.of("/videos/Let's Play/Folge 12.mp4", "LP", PathRules.LINUX),
        )
    }
}
