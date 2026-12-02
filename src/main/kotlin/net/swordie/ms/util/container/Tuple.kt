package net.swordie.ms.util.container

/**
 * A pair of values, [left] and [right].
 *
 * Kotlin's own `Pair` would do for new code, but this type is all over the packet and drop code (`new Tuple<>(item,
 * count)`), so it stays, with the same `getLeft()`/`getRight()` accessors. Unlike a `data class`, equality compares the
 * values through [java.util.Objects.equals], which keeps the historical behaviour where a `null` component compares
 * equal to another `null`.
 */
class Tuple<L, R>(left: L, right: R) {

    var left: L = left
    var right: R = right

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Tuple<*, *>) return false
        return java.util.Objects.equals(left, other.left) && java.util.Objects.equals(right, other.right)
    }

    override fun hashCode(): Int = java.util.Objects.hash(left, right)

    override fun toString(): String = "($left, $right)"
}
