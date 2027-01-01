package ink.stroh.stfuok.testkit

import java.util.random.RandomGenerator

/** A random generator whose bounded ints the test chooses; it checks that each value fits the bounds asked for. */
class FixedRandom(private vararg val values: Int) : RandomGenerator {
    private var next = 0

    override fun nextLong(): Long = throw UnsupportedOperationException("only bounded ints are fixed")

    override fun nextInt(origin: Int, bound: Int): Int {
        val value = values[next++ % values.size]
        check(value in origin until bound) { "$value is not in [$origin, $bound)" }
        return value
    }
}
