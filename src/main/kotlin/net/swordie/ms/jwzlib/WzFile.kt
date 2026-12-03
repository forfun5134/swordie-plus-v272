package net.swordie.ms.jwzlib

import net.swordie.ms.ServerConstants
import net.swordie.ms.jwzlib.common.WzHeader
import net.swordie.ms.jwzlib.io.WzInputStream
import net.swordie.ms.jwzlib.io.WzMappedInputStream
import org.apache.logging.log4j.LogManager
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.Objects
import java.util.concurrent.ConcurrentHashMap

/**
 * A .wz file, opened from whichever layout the wz folder has: a copy of the 64-bit client's Data folder, an XML
 * export, or one binary .wz per name (see the [WzFile] constructor and [image]).
 *
 * @author Brenterino
 */
class WzFile : WzObject<WzFile, WzObject<*, *>> {

    private var wzName: String = ""
    private var wzVersion: Short = 0
    private var rootDir: WzDirectory? = null
    private var srcPath: Path? = null

    constructor(wz: String, ver: Short) {
        wzName = wz
        wzVersion = ver
    }

    /**
     * Opens a .wz from the wz folder, in whichever layout it has:
     *  - a copy of the 64-bit client's Data folder (Etc\Etc_000.wz, ..., Packs\*.ms; see `WzDataReader`);
     *  - an XML export (a folder per .wz; see `WzXmlReader`);
     *  - or one binary .wz file per name.
     *
     * @throws WzDataException if the wz folder has none of these; its message says what to do
     */
    constructor(wz: String) : this(wz, ServerConstants.VERSION_FOR_WZ) {
        val path = Paths.get(wz)
        try {
            val xmlFolder = WzXmlReader.findFolder(path)
            if (xmlFolder != null) {
                srcPath = xmlFolder
                rootDir = WzXmlReader.readFolder(xmlFolder, wz)
            } else if (Files.isRegularFile(path)) {
                srcPath = path
                parse(WzMappedInputStream(path))
                addFromDataWz()
            } else {
                val category = WzDataReader.findCategory(path)
                if (category != null) {
                    srcPath = category
                    rootDir = WzDataReader.readCategory(category, wz)
                } else {
                    val dir = path.toAbsolutePath().parent
                    throw WzDataException(WzDataReader.problem(dir, path.fileName.toString()))
                }
            }
        } catch (e: WzDataException) {
            logOnce(e.message)
            throw e
        }
    }

    /** Reads the header, the encrypted version and the root directory of a binary .wz. */
    override fun parse(input: WzInputStream) {
        val h = WzHeader()
        h.IDENT = input.readStringByLen(4)
        h.FILE_SIZE = input.readInteger()
        input.skip(4) // just going to be 0
        h.FILE_START = input.readInteger()
        h.COPYRIGHT = input.readNullTerminatedString()
        input.setHeader(h)
        input.readShort() // enc ver
        input.setHash(getVersionHash(wzVersion.toInt()))
        val r = WzDirectory(wzName, h.FILE_START, h.FILE_SIZE, 0)
        r.parse(input)
        rootDir = r
    }

    /** The hash of a client version: `hash = (hash << 5) + c + 1` per digit, kept to 32 bits. */
    fun getVersionHash(ver: Int): Int {
        var ret = 0
        val v = ver.toString()
        for (c in v) {
            ret = ret shl 5
            ret += c.code
            ret += 1
        }
        return ret
    }

    fun getRoot(): WzDirectory? = rootDir

    override fun getName(): String = wzName

    override fun getChildren(): MutableMap<String, WzObject<*, *>>? = rootDir?.getChildren()

    override fun addChild(o: WzObject<*, *>) {
        // a file's children are its root directory's; nothing adds to a file directly
    }

    override fun compareTo(o: WzFile): Int = throw UnsupportedOperationException("Not supported yet.")

    override fun equals(o: Any?): Boolean {
        if (o is WzFile) {
            return o.wzName == wzName && o.wzVersion == wzVersion
        }
        return false
    }

    override fun hashCode(): Int {
        var hash = 7
        hash = 53 * hash + Objects.hashCode(wzName)
        hash = 53 * hash + wzVersion
        return hash
    }

    /**
     * @return the file or export folder this was read from; split names (Mob001.wz) can share one export folder
     */
    fun getSource(): Path? = srcPath

    /**
     * Merges the `Data<version>.wz` hotfix image into this file: its entries are `X.wz\a\b` paths, one per value to
     * override, and each value replaces (or adds) that node in this file's tree.
     */
    private fun addFromDataWz() {
        val dataPath = ServerConstants.HOTFIX_FILE
        if (!Files.isRegularFile(Paths.get(dataPath))) {
            return
        }
        val dataWz = WzImage(dataPath, 0, 0, 0)
        dataWz.parse(WzMappedInputStream(Paths.get(dataPath)))

        for (wzPathNode in dataWz) {
            val wzPath = wzPathNode.getName()
            val subPaths = wzPath.split("\\")
            val wzFilename = subPaths[0]
            val value = wzPathNode.getPropertyValue()

            val ownName = getName().split("/")
            if (ownName[ownName.size - 1].replace(".wz", "").equals(wzFilename, ignoreCase = true)) {
                // Ensure X won't be called if checking X001
                addDataWzProperty(subPaths, value)
            }
        }
    }

    private fun addDataWzProperty(subPaths: List<String>, value: WzProperty<*>?) {
        var curNode: WzObject<*, *>? = (this as WzObject<WzFile, WzObject<*, *>>)
        // skip idx 0, as this has the filename
        for (i in 1 until subPaths.size - 1) {
            if (curNode == null) {
                break
            }
            @Suppress("UNCHECKED_CAST")
            curNode = curNode.getChild(subPaths[i]) as WzObject<*, *>?
        }
        val valueNodeName = subPaths[subPaths.size - 1]
        if (curNode != null) {
            val child = curNode.getChild(valueNodeName)
            if (child == null) {
                // a missing node is added with the hotfix value's own type; the Java's `new WzProperty<>` read the
                // value's static type as E, which here has to be spelled out
                val v = value?.getValue()
                val added: WzProperty<*> = when (v) {
                    is Int -> WzProperty(valueNodeName, v, WzProperty.Type.UNSIGNED_SHORT)
                    is Short -> WzProperty(valueNodeName, v, WzProperty.Type.UNSIGNED_SHORT)
                    is String -> WzProperty(valueNodeName, v, WzProperty.Type.UNSIGNED_SHORT)
                    else -> WzProperty<Any?>(valueNodeName, v, WzProperty.Type.UNSIGNED_SHORT)
                }
                (curNode as WzProperty<*>).addChild(added)
            } else {
                // the hotfix may change a value's type (a string becoming an int), so the node keeps its own E
                @Suppress("UNCHECKED_CAST")
                (child as WzProperty<Any?>).setValue(value?.getValue())
            }
        }
    }

    companion object {

        private val log = LogManager.getLogger(WzFile::class.java)

        private val OPENED = ConcurrentHashMap<String, WzFile>()

        private val LOGGED: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private fun logOnce(message: String?) {
            // the Java passed the message straight to the set: a null message is logged once as its "null" text
            if (LOGGED.add(message ?: "null")) {
                log.error(message)
            }
        }

        /**
         * One image of a .wz, by its path inside it (Map/Map4/410009100.img). From an XML export only that image's
         * file is read: opening the export lists every file in it first (Map.wz: 24,000 files, up to a minute from a
         * cold disk).
         *
         * @return the image, or null if the .wz has none at that path
         */
        @JvmStatic
        fun image(wz: String, imagePath: String): WzObject<*, *>? {
            val xmlFolder = WzXmlReader.findFolder(Paths.get(wz))
            if (xmlFolder != null) {
                return WzXmlReader.readImageAt(xmlFolder, imagePath)
            }
            val file = OPENED.computeIfAbsent(wz) { WzFile(it) }
            // a binary .wz's images share its stream: each is parsed while the file is held
            synchronized(file) {
                val image = file.getChildByPath(imagePath)
                if (image is WzImage) {
                    image.getChildren()
                }
                return image
            }
        }
    }
}
