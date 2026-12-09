package ink.stroh.stfuok.adapter.persistence

import org.springframework.jdbc.support.KeyHolder

/** The id the database generated for the row just inserted. */
internal fun KeyHolder.generatedId(): Long = requireNotNull(keys?.get("id") ?: key) { "no generated id" }.let { (it as Number).toLong() }

/** An enum stored by name (DEC Q69). */
internal inline fun <reified E : Enum<E>> enumOf(name: String): E = enumValueOf<E>(name)
