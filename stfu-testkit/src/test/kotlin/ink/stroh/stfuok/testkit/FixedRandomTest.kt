package ink.stroh.stfuok.testkit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FixedRandomTest {

    @Test
    fun boundedIntsComeInTheGivenOrderAndMustFitTheBounds() {
        val random = FixedRandom(17, 59)

        assertEquals(listOf(17, 59), listOf(random.nextInt(1, 60), random.nextInt(1, 60)))
        assertFailsWith<IllegalStateException> { FixedRandom(60).nextInt(1, 60) }
    }
}
