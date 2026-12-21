package ink.stroh.stfuok.playlistservice.testkit

import java.util.random.RandomGenerator

/** A random source that always gives [value] (bounded calls give it unchanged). */
class FixedRandom(private val value: Int) : RandomGenerator {
    override fun nextLong(): Long = value.toLong()

    override fun nextInt(origin: Int, bound: Int): Int {
        require(value in origin until bound) { "$value is outside [$origin, $bound)" }
        return value
    }
}
