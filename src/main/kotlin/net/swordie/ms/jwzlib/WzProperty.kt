package net.swordie.ms.jwzlib

import net.swordie.ms.jwzlib.common.MP3
import net.swordie.ms.jwzlib.common.PNG
import net.swordie.ms.jwzlib.io.WzInputStream
import org.apache.logging.log4j.LogManager
import java.awt.Point
import java.util.Objects

/**
 * One node of a .wz tree: a value (int, string, vector, UOL, ...) or a container with children.
 *
 * [value] is `E`, which the Java left unconstrained and the callers use as `WzProperty<String>`,
 * `WzProperty<Integer>`, `WzProperty<Point>` and so on — so this stays a plain `E` and the conversions in
 * [getIntValue]/[getLongValue] test the boxed type, exactly as the Java did.
 *
 * @author Brenterino
 */
open class WzProperty<E> @JvmOverloads constructor(
    private var name: String?,
    private var value: E?,
    // private, so it is a plain field: a public `val` would get an implicit getPType() next to getPropertyType()
    private var pType: Type?,
    contain: Boolean = false,
) : WzObject<WzProperty<E>, WzProperty<*>>() {

    private var blocksize: Int = 0
    private var offset: Int = 0
    private var children: MutableMap<String, WzProperty<*>>? = if (contain) LinkedHashMap() else null

    fun getBlocksize(): Int = blocksize

    fun setBlocksize(sz: Int) {
        blocksize = sz
    }

    fun getOffset(): Int = offset

    fun setOffset(offset: Int) {
        this.offset = offset
    }

    fun getValue(): E? = value

    /**
     * The value as an int: an int, a short, a long, a float or a string holding one; 0 for null and "". Anything
     * else throws, as the Java did (a caller that hits it is reading the wrong property).
     */
    fun getIntValue(): Int {
        val v = value
        return when (v) {
            is Int -> v
            is Short -> v.toInt()
            is Long -> v.toInt()
            is Float -> v.toInt()
            is String -> if (v.isEmpty()) 0 else v.trim().toInt()
            null -> 0
            else -> throw UnsupportedOperationException("Cannot get int value of class " + v::class.java)
        }
    }

    fun getLongValue(): Long {
        val v = value
        return when (v) {
            is Long -> v
            is Int -> v.toLong()
            is String -> if (v.isEmpty()) 0L else v.trim().toLong()
            null -> 0L
            else -> throw UnsupportedOperationException("Cannot get long value of class " + v::class.java)
        }
    }

    override fun toString(): String = value?.toString() ?: ""

    fun setValue(ele: E?) {
        value = ele
    }

    override fun parse(input: WzInputStream) {
        // a property parses itself when it is read; WzProperty.parse(in, offset, parent) reads a container's children
    }

    // a null name is possible (an unnamed node the XML reader builds a child for is dropped there, but the
    // parse of a text .img can still produce one): the Java's sb.append((String) null) was "null"
    override fun getName(): String = name ?: "null"

    override fun getChildren(): MutableMap<String, WzProperty<*>>? = children

    override fun compareTo(o: WzProperty<E>): Int =
        throw UnsupportedOperationException("Not supported yet.")

    fun getPropertyType(): Type? = pType

    override fun addChild(o: WzProperty<*>) {
        val c = children
        if (c != null) {
            o.setParent(this)
            c[o.getName()] = o
        }
    }

    override fun equals(o: Any?): Boolean {
        if (o is WzProperty<*>) {
            return o.pType == pType && o.name == name && o.value == value
        }
        return false
    }

    override fun hashCode(): Int {
        var hash = 5
        hash = 37 * hash + (pType?.hashCode() ?: 0)
        hash = 37 * hash + Objects.hashCode(name)
        return hash
    }

    /** The kind of value a property holds; [isInteger] covers the two the loaders read as numbers. */
    enum class Type {
        NULL,
        UNSIGNED_SHORT,
        COMPRESSED_INTEGER,
        COMPRESSED_LONG,
        BYTE_FLOAT,
        DOUBLE,
        STRING,
        SUB_PROPERTY,
        CANVAS,
        VECTOR,
        CONVEX,
        SOUND,
        UOL,
        PNG,
        ;

        fun isInteger(): Boolean = this == UNSIGNED_SHORT || this == COMPRESSED_INTEGER
    }

    companion object {

        const val PARSE_AUDIO_VIDEO_PIC: Boolean = false

        private val log = LogManager.getLogger(WzProperty::class.java)

        /**
         * Reads [parent]'s children: a count, then per entry a name, a type tag and the value. A block-typed entry
         * (0x09, the "extended" properties) carries its size, so the caller can skip whatever the value part held
         * that isn't read (bitmaps, sounds).
         */
        @JvmStatic
        fun parse(input: WzInputStream, offset: Int, parent: WzObject<*, *>) {
            // the nodes this reads into are always containers of properties (an image, a SubProperty, a canvas)
            @Suppress("UNCHECKED_CAST")
            val target = parent as WzObject<*, WzProperty<*>>
            val count = input.readCompressedInteger()
            for (i in 0 until count) {
                val name = input.readStringBlock(offset)
                val t = input.read()
                when (t) {
                    0x00 -> target.addChild(WzProperty<Any?>(name, null, Type.NULL))
                    0x02, 0x0B -> target.addChild(WzProperty<Short>(name, input.readShort(), Type.UNSIGNED_SHORT))
                    0x03, 0x13 ->
                        target.addChild(WzProperty<Int>(name, input.readCompressedInteger(), Type.COMPRESSED_INTEGER))

                    0x04 -> {
                        val s = input.read()
                        when (s) {
                            0x00 -> target.addChild(WzProperty<Float>(name, 0.0f, Type.BYTE_FLOAT))
                            0x80 -> target.addChild(WzProperty<Float>(name, input.readFloat(), Type.BYTE_FLOAT))
                            else -> {}
                        }
                    }

                    0x05 -> target.addChild(WzProperty<Double>(name, input.readDouble(), Type.DOUBLE))
                    0x08 -> target.addChild(WzProperty<String>(name, input.readStringBlock(offset), Type.STRING))
                    0x09 -> {
                        val bsize = input.readInteger()
                        val eob = bsize + input.getPosition()
                        val extended = parseExtended(input, name, offset)
                        if (extended != null) {
                            extended.setBlocksize(bsize)
                            target.addChild(extended)
                        }
                        input.seek(eob)
                    }

                    0x14 -> target.addChild(WzProperty<Long>(name, input.readCompressedLong(), Type.COMPRESSED_LONG))
                    else -> {}
                }
            }
        }

        /**
         * Reads the value part of a block-typed entry: a nested property block (`P`), a canvas (`C`), a vector or
         * convex shape (`S`), a sound (`S...o`), a UOL link (`U`) or raw data (`R`, skipped).
         */
        private fun parseExtended(input: WzInputStream, name: String, offset: Int): WzProperty<*>? {
            val iname = input.readStringBlock(offset)
            var child: WzProperty<*>? = null
            if (iname.isNotEmpty()) {
                // the Java's `break`s left its `if`; a branch here leaves the `when` the same way
                when (iname[0]) {
                    'P' -> {
                        child = WzProperty<Any?>(name, null, Type.SUB_PROPERTY, true)
                        input.skip(2)
                        parse(input, offset, child)
                    }

                    'C' -> {
                        if (iname == "Canvas") {
                            val canvas = WzProperty<PNG>(name, null, Type.CANVAS, true)
                            canvas.setOffset(input.getPosition())
                            input.skip(1)
                            if (input.read() == 1) {
                                input.skip(2)
                                parse(input, offset, canvas)
                            }
                            // the bitmap after the properties isn't used: the caller skips to the end of the block
                            child = canvas
                        }
                        // anything else (Canvas#Video) holds nothing the server reads
                    }

                    'S' -> when (iname[1]) {
                        'h' -> {
                            if (iname == "Shape2D#Vector2D") {
                                val vector = Point()
                                vector.x = input.readCompressedInteger()
                                vector.y = input.readCompressedInteger()
                                child = WzProperty<Point>(name, vector, Type.VECTOR)
                            } else {
                                val convex = WzProperty<Any?>(name, null, Type.CONVEX, true)
                                child = convex
                                val ccount = input.readCompressedInteger()
                                for (x in 0 until ccount) {
                                    parseExtended(input, name, offset)?.let { convex.addChild(it) }
                                }
                            }
                        }

                        'o' -> {
                            // the sound data isn't used: the caller skips to the end of the block
                            child = WzProperty<MP3>(name, null, Type.SOUND)
                        }

                        else -> {}
                    }

                    'U' -> {
                        input.skip(1)
                        val ut = input.read()
                        var link: String? = null
                        when (ut) {
                            0x00 -> link = input.readString()
                            0x01 -> link = input.readString(offset + input.readInteger())
                            else -> {}
                        }
                        if (link != null) {
                            child = WzProperty<String>(name, link, Type.UOL)
                        }
                    }

                    'R' -> {
                        // RawData (e.g. effect data blobs): nothing the server reads
                    }

                    else -> log.info(String.format("Unknown extended property type found %s.%n", iname))
                }
            }
            return child
        }
    }
}
