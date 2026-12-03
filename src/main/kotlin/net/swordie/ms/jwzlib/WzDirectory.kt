package net.swordie.ms.jwzlib

import net.swordie.ms.jwzlib.io.WzInputStream
import net.swordie.ms.jwzlib.util.GenericUtil
import java.util.Objects

/**
 * A folder of a .wz: images and sub-directories, read from the file's directory table.
 *
 * [getChildren] merges the two maps, built on first use and dropped whenever [putChild] adds one (the XML and .ms
 * readers build directories after the fact).
 *
 * @author Brenterino
 */
class WzDirectory : WzObject<WzDirectory, WzObject<*, *>> {

    private var dirName: String = ""
    private var cksum: Int = 0
    private var blockSize: Int = 0
    private var dirOffset: Int = 0
    private var combined: MutableMap<String, WzObject<*, *>>? = null
    // names that are not getImages()/getDirectories() spelled out: a `val images` would get an implicit getImages()
    private val imgs: MutableMap<String, WzObject<WzImage, *>> = LinkedHashMap()
    private val dirs: MutableMap<String, WzObject<WzDirectory, *>> = LinkedHashMap()

    constructor(n: String) {
        dirName = n
    }

    constructor(n: String, off: Int, size: Int, cs: Int) {
        dirName = n
        dirOffset = off
        cksum = cs
        blockSize = size
    }

    override fun parse(input: WzInputStream) {
        input.seek(dirOffset)
        val count = input.readCompressedInteger()
        for (i in 0 until count) {
            var t = input.readByte()
            val n: String
            val rem: Int
            if (t == 1.toByte()) {
                input.readInteger()
                input.readShort()
                input.readInteger()
                continue
            } else if (t == 2.toByte()) {
                val sOff = input.readInteger()
                rem = input.getPosition()
                input.seek(sOff + input.getHeader()!!.FILE_START)
                t = input.readByte()
                n = input.readString()
            } else if (t == 3.toByte() || t == 4.toByte()) {
                n = input.readString()
                rem = input.getPosition()
            } else {
                System.out.printf( // hardcode-ok
                    "parent=%s,name=%s,offset=%s,pos=%s,t=%s%n",
                    getName(), "unk", dirOffset, input.getPosition(), t,
                )
                continue
            }
            input.seek(rem)
            val fsize = input.readCompressedInteger()
            val cs = input.readCompressedInteger()
            val off = input.readOffset()
            when (t) {
                0x03.toByte() -> {
                    val d = WzDirectory(n, off, fsize, cs)
                    dirs[d.getName()] = d
                    d.setParent(this)
                }

                else -> {
                    val img = WzImage(n, off, fsize, cs)
                    img.setStoredInput(input)
                    imgs[img.getName()] = img
                    img.setParent(this)
                }
            }
        }
        for (d in dirs.values.toList()) {
            d.parse(input)
        }
    }

    fun getChecksum(): Int = cksum

    fun getBlocksize(): Int = blockSize

    override fun getName(): String = dirName

    fun getImages(): MutableMap<String, WzObject<WzImage, *>> = imgs

    fun getDirectories(): MutableMap<String, WzObject<WzDirectory, *>> = dirs

    fun getImage(name: String): WzObject<*, *>? = imgs[name]

    fun getDirectory(name: String): WzObject<*, *>? = dirs[name]

    override fun getChildren(): MutableMap<String, WzObject<*, *>> {
        var c = combined
        if (c == null) {
            // the type arguments are spelled out: the two maps' value types differ, and the Java merged them raw
            c = LinkedHashMap<String, WzObject<*, *>>(
                GenericUtil.combineMaps<String, WzObject<*, *>>(imgs, dirs),
            )
            combined = c
        }
        return c
    }

    override fun compareTo(o: WzDirectory): Int = throw UnsupportedOperationException("Not supported yet.")

    override fun addChild(o: WzObject<*, *>) {
        // children are only added through putChild, which keeps the two maps apart
    }

    /** Adds an image or directory built outside [parse], for the XML and .ms readers. */
    @Suppress("UNCHECKED_CAST")
    internal fun putChild(o: WzObject<*, *>) {
        if (o is WzDirectory) {
            dirs[o.getName()] = o as WzObject<WzDirectory, *>
        } else {
            imgs[o.getName()] = o as WzObject<WzImage, *>
        }
        o.setParent(this)
        combined = null
    }

    override fun equals(o: Any?): Boolean {
        if (o is WzDirectory) {
            return o.blockSize == blockSize && o.cksum == cksum && o.dirName == dirName
        }
        return false
    }

    override fun hashCode(): Int {
        var hash = 7
        hash = 17 * hash + Objects.hashCode(dirName)
        hash = 17 * hash + cksum
        hash = 17 * hash + blockSize
        hash = 17 * hash + dirOffset
        return hash
    }
}
