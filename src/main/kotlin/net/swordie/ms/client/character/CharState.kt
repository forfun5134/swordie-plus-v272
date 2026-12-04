package net.swordie.ms.client.character

import java.util.concurrent.ConcurrentHashMap
import java.util.function.BinaryOperator
import java.util.function.Supplier

/**
 * State a system keeps for one character, under a key the system declares (its value type stays the system's own).
 * [Char.getSession] lives as long as the character's Char: a login, or until a channel change.
 * [kept] lives as long as the server, across the character's logins (notice and use throttles).
 */
class CharState {

    /**
     * A typed key. The type parameter is erased, so the key only carries the type for the compiler: two keys of the
     * same type are still distinct entries, as they were in Java.
     */
    class Key<T> internal constructor()

    private val values: MutableMap<Key<*>, Any?> = ConcurrentHashMap()

    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: Key<T>): T? = values[key] as T?

    @Suppress("UNCHECKED_CAST")
    fun <T> getOrDefault(key: Key<T>, fallback: T): T = values.getOrDefault(key, fallback) as T

    fun <T> put(key: Key<T>, value: T) {
        values[key] = value
    }

    /** @return the value it replaced, or null */
    @Suppress("UNCHECKED_CAST")
    fun <T> replace(key: Key<T>, value: T): T? = values.put(key, value) as T?

    @Suppress("UNCHECKED_CAST")
    fun <T> remove(key: Key<T>): T? = values.remove(key) as T?

    fun has(key: Key<*>): Boolean = values.containsKey(key)

    /** Removes the value only while it is still this one. */
    fun <T> remove(key: Key<T>, value: T): Boolean = values.remove(key, value)

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> computeIfAbsent(key: Key<T>, value: Supplier<T>): T =
        values.computeIfAbsent(key) { value.get() } as T

    /** @return the merged value, or null when the merge removed the entry */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> merge(key: Key<T>, value: T, remapping: BinaryOperator<T>): T? =
        (values as MutableMap<Key<T>, T>).merge(key, value) { a, b -> remapping.apply(a, b) }

    companion object {
        /** @return the state kept for a character id until the server stops, whichever Char it is logged in as */
        @JvmStatic
        fun kept(charId: Int): CharState = Char.keptState(charId)

        /** @return a new key whose values are of type T */
        @JvmStatic
        fun <T> key(): Key<T> = Key()
    }
}
