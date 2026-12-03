package net.swordie.ms.jwzlib

import net.swordie.ms.jwzlib.io.WzInputStream
import java.util.Collections

/**
 * The parent of everything inside a WZ-formatted file: a property, an image or a directory.
 *
 * `E` is this object's own type (what [resolve] and [compareTo] take), `T` the type of its children. Java callers
 * write `WzObject<?, ?>` almost everywhere and iterate it as `WzObject<?, ?>`, so the wildcards have to stay
 * Java-visible: this class is generic exactly as the Java was, and [getChild] keeps returning a possibly-null `T`
 * (the callers test `getChild("x") == null`).
 *
 * Kotlin does not accept the Java's raw self-referential bound (`E extends WzObject`): a type parameter's bound may
 * not mention the class it is declared on without a wildcard. `WzObject<*, *>` is the wildcard form of the same
 * bound; the erased signature Java sees is unchanged.
 *
 * @author Brenterino
 */
abstract class WzObject<E : WzObject<E, *>, T> : Comparable<E>, Iterable<T> {

    private var par: WzObject<*, *>? = null

    fun getParent(): WzObject<*, *>? = par

    fun setParent(o: WzObject<*, *>?) {
        par = o
    }

    /** This object as its own type. An unchecked cast in the Java too: `WzFile` is a `WzObject<WzFile, …>`. */
    @Suppress("UNCHECKED_CAST")
    fun resolve(): E = this as E

    fun getFullPath(): String = getFullPath(StringBuilder(getName()))

    private fun getFullPath(sb: StringBuilder): String {
        var cPar = par
        while (cPar != null) {
            sb.insert(0, "/")
            sb.insert(0, cPar.getName())
            cPar = cPar.getParent()
        }
        return sb.toString()
    }

    /** Walks a `a/b/c` path from this node; null as soon as one step is missing. */
    fun getChildByPath(name: String): WzObject<*, *>? {
        val split = name.split("/")
        var cur: WzObject<*, *>? = this
        for (child in split) {
            // the Java did `cur = cur.getChild(...)` and then broke on null: an NPE on a badly nested path either way
            // getChild returns the raw T here (a star-projected one), which Kotlin cannot see as a WzObject untill
            // it is cast; the Java assignment was the same unchecked one
            @Suppress("UNCHECKED_CAST")
            cur = (cur?.getChild(child) as WzObject<*, *>?) ?: return null
        }
        return cur
    }

    open fun getChild(name: String): T? {
        val children = getChildren()
        return children?.get(name)
    }

    /**
     * The child, or a [WzEmpty] holding [defaultValue]. The two "with a default" overloads return that empty node
     * cast to `T`, which is an unchecked cast the Java also made: the callers only read [WzProperty.getValue] or
     * call `toString()` on it.
     */
    // no `@JvmOverloads`: a one-argument version would read as the plain getChild(String)
    @Suppress("UNCHECKED_CAST")
    open fun getChild(name: String, defaultValue: Any?): T =
        getChild(name) ?: (WzEmpty<Any?>("empty", defaultValue) as T)

    @Suppress("UNCHECKED_CAST")
    open fun getChild(defaultValue: Any?, vararg possibleNames: String): T {
        for (name in possibleNames) {
            val child = getChild(name)
            if (child != null) {
                return child
            }
        }
        return WzEmpty<Any?>("empty", defaultValue) as T
    }

    fun hasChild(name: String): Boolean {
        // a leaf (a canvas link, a value) has no child map
        val children = getChildren()
        return children != null && children.containsKey(name)
    }

    /**
     * Follows a UOL link: a path of names from this node's parent, where `..` walks up.
     *
     * @return the node the path names, cast to a property — the callers always link to a property
     */
    @Suppress("UNCHECKED_CAST")
    fun resolveLink(path: String): WzProperty<*>? {
        val split = path.split("/")
        var cur: WzObject<*, *>? = getParent() // supposed to be parent (?)
        for (s in split) {
            @Suppress("UNCHECKED_CAST")
            cur = if (s == "..") cur?.getParent() else cur?.getChild(s) as WzObject<*, *>?
        }
        return cur as? WzProperty<*>
    }

    abstract fun parse(input: WzInputStream)

    abstract fun getName(): String

    abstract fun addChild(o: T)

    /** Null for a leaf: a property without children, and every property of a parsed image until it has any. */
    abstract fun getChildren(): MutableMap<String, T>?

    override abstract fun compareTo(o: E): Int

    override fun iterator(): Iterator<T> {
        val children = getChildren()
        if (children != null) {
            return children.values.iterator()
        }
        return Collections.emptyIterator<T>()
    }

    /** Empties an image (it is re-read on next use) or clears a property's children. */
    fun clear() {
        if (this is WzImage) {
            unparse()
        } else {
            // a leaf has nothing to clear; the Java would have thrown on its null map here
            getChildren()?.clear()
        }
    }

    /** Kotlin's `protected` would not allow `WzFile` to call this on another node, where Java's did. */
    internal fun getPropertyValue(): WzProperty<*>? = this as? WzProperty<*>
}
