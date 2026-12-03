package net.swordie.ms.util

import java.lang.reflect.Modifier

/**
 * The size of an object of a class in bytes, from the field offsets [sun.misc.Unsafe] reports: `(maxOffset / word + 1)
 * * word`, i.e. the instance part of the class without its header padding.
 *
 * Nothing in the server calls this; it is a measuring tool kept for when a cache of small objects needs a size.
 */
object ClassSizeChecker {

    private val NR_BITS: Int = System.getProperty("sun.arch.data.model").toInt()
    private const val BYTE = 8
    private val WORD: Int = NR_BITS / BYTE
    private const val MIN_SIZE = 16

    /** `sun.misc.Unsafe.theUnsafe`; loading this class fails loudly when it cannot be read. */
    @JvmField
    val UNSAFE: sun.misc.Unsafe = run {
        var theUnsafe: Any? = null
        var failure: Exception? = null
        try {
            val uc = Class.forName("sun.misc.Unsafe")
            val f = uc.getDeclaredField("theUnsafe")
            f.isAccessible = true
            theUnsafe = f.get(uc)
        } catch (e: Exception) {
            failure = e
        }
        if (theUnsafe == null) {
            throw Error("Could not obtain access to sun.misc.Unsafe", failure)
        }
        theUnsafe as sun.misc.Unsafe
    }

    @JvmStatic
    fun sizeOf(srcIn: Class<*>): Int {
        var src: Class<*>? = srcIn
        val instanceFields = ArrayList<java.lang.reflect.Field>()
        do {
            if (src == Object::class.java) {
                return MIN_SIZE
            }
            for (f in src!!.declaredFields) {
                if ((f.modifiers and Modifier.STATIC) == 0) {
                    instanceFields.add(f)
                }
            }
            src = src.superclass
        } while (instanceFields.isEmpty())
        var maxOffset = 0L
        for (f in instanceFields) {
            val offset = UNSAFE.objectFieldOffset(f)
            if (offset > maxOffset) {
                maxOffset = offset
            }
        }
        return (maxOffset.toInt() / WORD + 1) * WORD
    }
}
