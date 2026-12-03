package net.swordie.ms.jwzlib

import net.swordie.ms.jwzlib.io.WzInputStream
import net.swordie.ms.jwzlib.io.WzMappedInputStream
import org.apache.logging.log4j.LogManager
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.Path
import java.util.Objects

/**
 * One image of a .wz (`Map/Map4/410009100.img`): a lazy tree of [WzProperty] children.
 *
 * The children are read the first time they are asked for, from [store] (a file's stream, positioned at the image's
 * offset) or, for a .ms pack or an XML export, from [xmlSource] (a `fill` callback that builds them).
 *
 * @author Brenterino
 */
class WzImage : WzObject<WzImage, WzProperty<*>> {

    // plain fields, because getName()/getOffset()/getChecksum()/getBlocksize() are written out: a `val name` would
    // be given an implicit getName() on the JVM next to the explicit one
    private var imgName: String = ""
    private var imgOffset: Int = 0
    private var cksum: Int = 0
    private var blockSize: Int = 0
    private var parsed: Boolean = false
    private var store: WzInputStream? = null

    /** A standalone image (an unpacked .img file): it carries its own hash and its properties start at once. */
    private var alone: Boolean = false

    private var xmlSource: WzXmlReader.Source? = null
    // not a `val children`: getChildren() is written out, and an implicit getChildren() next to it would clash
    private val kids: MutableMap<String, WzProperty<*>> = LinkedHashMap()

    constructor(n: String, input: WzInputStream) : this(n, 4, 0, 0) {
        store = input
        alone = true
    }

    constructor(n: String, off: Int, sz: Int, cs: Int) {
        imgName = n
        cksum = cs
        blockSize = sz
        imgOffset = off
    }

    fun setStoredInput(input: WzInputStream?) {
        store = input
    }

    internal fun setXmlSource(source: WzXmlReader.Source?) {
        xmlSource = source
    }

    override fun parse(input: WzInputStream) {
        if (parsed) {
            return
        }
        if (alone) {
            input.setHash(input.readInteger())
        } else {
            input.seek(imgOffset)
        }
        val b = input.readByte()
        if (b != 0x73.toByte() || input.readString() != "Property" || input.readShort() != 0.toShort()) {
            log.info(String.format("Incorrect offset detected for Image %s: %s%n", getName(), imgOffset))
            return
        }
        try {
            WzProperty.parse(input, imgOffset, this)
        } catch (e: Exception) {
            log.error("WzImage.parse", e)
        }
        parsed = true
    }

    /**
     * Writes the image as a standalone .img: the hash as an int, then its block. Only a mapped file can be copied in
     * one piece; any other stream is read.
     */
    @Throws(IOException::class)
    fun exportImage(dst: Path) {
        val s = store
        if (!alone && s != null) {
            // a mapped file is copied out of the map in one piece; any other stream is read
            val data: ByteBuffer? = if (s is WzMappedInputStream) s.subMap(imgOffset, blockSize) else null
            Files.deleteIfExists(dst)
            FileOutputStream(dst.toFile()).use { fout ->
                val bb = ByteBuffer.allocate(4)
                bb.order(ByteOrder.LITTLE_ENDIAN).putInt(s.getHash())
                fout.write(bb.array())
                if (data != null) {
                    val raw = ByteArray(data.remaining())
                    data.get(raw, 0, data.remaining())
                    fout.write(raw)
                    fout.flush()
                } else {
                    s.seek(imgOffset)
                    fout.write(s.readBytes(blockSize))
                    fout.flush()
                }
            }
        }
    }

    override fun getName(): String = imgName

    fun getChecksum(): Int = cksum

    internal fun getOffset(): Int = imgOffset

    fun getBlocksize(): Int = blockSize

    /** Drops the children so the next read parses them again. */
    fun unparse() {
        if (parsed) {
            kids.clear()
            parsed = false
        }
    }

    /** For images that do not have the hash value included. */
    fun forceUnknownHash() {
        alone = false
        imgOffset = 0
    }

    override fun getChild(name: String): WzProperty<*>? = getChildren()[name]

    override fun getChildren(): MutableMap<String, WzProperty<*>> {
        if (!parsed) {
            val source = xmlSource
            if (source != null) {
                source.fill(this)
                parsed = true
            } else {
                parse(store!!)
            }
        }
        return kids
    }

    override fun addChild(o: WzProperty<*>) {
        o.setParent(this)
        kids[o.getName()] = o
    }

    override fun compareTo(o: WzImage): Int = throw UnsupportedOperationException("Not supported yet.")

    override fun equals(o: Any?): Boolean {
        if (o is WzImage) {
            return o.imgName == imgName && o.blockSize == blockSize && o.cksum == cksum && o.imgOffset == imgOffset
        }
        return false
    }

    override fun hashCode(): Int {
        var hash = 7
        hash = 97 * hash + Objects.hashCode(imgName)
        hash = 97 * hash + imgOffset
        hash = 97 * hash + cksum
        hash = 97 * hash + blockSize
        hash = 97 * hash + (if (parsed) 1 else 0)
        return hash
    }

    companion object {
        private val log = LogManager.getLogger(WzImage::class.java)
    }
}
