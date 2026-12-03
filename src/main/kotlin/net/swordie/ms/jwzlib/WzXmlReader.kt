package net.swordie.ms.jwzlib

import org.apache.logging.log4j.LogManager
import java.io.BufferedInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.regex.Pattern
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import javax.xml.stream.XMLStreamException
import javax.xml.stream.XMLStreamReader
import net.swordie.ms.jwzlib.common.MP3
import net.swordie.ms.jwzlib.common.PNG
import java.awt.Point

/**
 * Reads an XML export of a .wz file (a folder of X.img.xml or X.xml files) into the same tree the binary reader
 * builds, so the loaders work on either. Images are parsed when first used.
 *
 *  - Both common export formats are read: `imgdir/int/float/canvas/vector x="" y=""` and
 *    `dir/int32/single/png/vector value="x, y"`.
 *  - Numbered data packs (Skill_00000, ...) are merged into their parent folder, as the client does.
 *  - A file name like Map002.wz or Mob2.wz with no folder of its own falls back to Map.wz / Mob.wz.
 *  - A Quest.wz that only has per-quest QuestData images also offers Check.img, Act.img, QuestInfo.img and
 *    Say.img, built from them.
 */
internal object WzXmlReader {

    private val log = LogManager.getLogger(WzXmlReader::class.java)

    /** Fills an image's children; a .ms pack and an XML file both hand one to [WzImage]. */
    fun interface Source {
        fun fill(image: WzImage)
    }

    private val DATA_PACK: Pattern = Pattern.compile(".+_\\d{5}")
    private val SPLIT_FILE: Pattern = Pattern.compile("\\d+\\.wz$")
    private val QUEST_PARTS = arrayOf("Check", "Act", "QuestInfo", "Say")

    // Kotlin does not see a Java interface's static `newFactory()` on the interface type; calling it through the
    // class literal (reflection) is the same lookup the Java's static call made.
    private val FACTORY: XMLInputFactory =
        XMLInputFactory::class.java.getMethod("newFactory").invoke(null) as XMLInputFactory

    init {
        FACTORY.setProperty(XMLInputFactory.SUPPORT_DTD, false)
        FACTORY.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
        // exports keep images and sounds as base64 attributes, far past the JDK's default size limits
        for (limit in arrayOf("jdk.xml.maxGeneralEntitySizeLimit", "jdk.xml.totalEntitySizeLimit")) {
            try {
                FACTORY.setProperty(limit, 0)
            } catch (e: IllegalArgumentException) {
                log.error("XML reader: cannot lift $limit")
            }
        }
    }

    /**
     * @return the export folder for this .wz path, or null if the path is a binary .wz file (or nothing is there)
     */
    fun findFolder(wz: Path): Path? {
        if (Files.isRegularFile(wz)) {
            return null
        }
        if (Files.isDirectory(wz)) {
            return wz
        }
        val name = wz.fileName.toString()
        val base = SPLIT_FILE.matcher(name).replaceFirst(".wz")
        val parent = wz.parent
        if (base != name && parent != null && Files.isDirectory(parent.resolve(base))) {
            return parent.resolve(base)
        }
        return null
    }

    fun readFolder(folder: Path, name: String): WzDirectory {
        val root = WzDirectory(name)
        addEntries(root, folder)
        if (folder.fileName.toString().equals("Quest.wz", ignoreCase = true)) {
            addQuestParts(root, folder.resolve("QuestData"))
        }
        return root
    }

    private fun addEntries(target: WzDirectory, folder: Path) {
        val entries: List<Path> = try {
            Files.list(folder).use { it.sorted().toList() }
        } catch (e: IOException) {
            throw IllegalStateException("Cannot list $folder", e)
        }
        for (entry in entries) {
            val fileName = entry.fileName.toString()
            if (Files.isDirectory(entry)) {
                if (DATA_PACK.matcher(fileName).matches()) {
                    addEntries(target, entry)
                } else {
                    val existing = target.getDirectory(fileName)
                    val child = if (existing is WzDirectory) {
                        existing
                    } else {
                        WzDirectory(fileName).also { target.putChild(it) }
                    }
                    addEntries(child, entry)
                }
            } else if (fileName.endsWith(".xml")) {
                var imageName = fileName.substring(0, fileName.length - 4)
                if (!imageName.endsWith(".img")) {
                    imageName += ".img"
                }
                val image = WzImage(imageName, 0, 0, 0)
                image.setXmlSource { img -> readImage(entry, img) }
                target.putChild(image)
            }
        }
    }

    /**
     * The image at this path of the export (Map/Map4/410009100.img), read alone: the folders on the way are entered
     * by name, in the folder itself and in each of its data packs, as [addEntries] merges them, so the rest of the
     * export is never listed. The image has no parent. Null if the export has no file for it.
     */
    fun readImageAt(folder: Path, imagePath: String): WzImage? {
        val parts = imagePath.split("/")
        val last = parts[parts.size - 1]
        val imageName = if (last.endsWith(".img")) last else "$last.img"
        val file = find(folder, parts, 0, imageName) ?: return null
        val image = WzImage(imageName, 0, 0, 0)
        image.setXmlSource { img -> readImage(file, img) }
        return image
    }

    private fun find(dir: Path, parts: List<String>, depth: Int, imageName: String): Path? {
        if (depth == parts.size - 1) {
            val names = listOf(imageName + ".xml", imageName.substring(0, imageName.length - 4) + ".xml")
            for (fileName in names) {
                if (Files.isRegularFile(dir.resolve(fileName))) {
                    return dir.resolve(fileName)
                }
            }
            for (fileName in names) {
                val found = entries(dir, fileName, false)
                if (found.isNotEmpty()) {
                    return found[0]
                }
            }
            return null
        }
        for (sub in entries(dir, parts[depth], true)) {
            val file = find(sub, parts, depth + 1, imageName)
            if (file != null) {
                return file
            }
        }
        return null
    }

    /** A folder's files or subfolders by this name: its own, then those in its data packs (Skill_00000, ...). */
    private fun entries(dir: Path, name: String, folder: Boolean): List<Path> {
        val res = ArrayList<Path>()
        val direct = dir.resolve(name)
        if (if (folder) Files.isDirectory(direct) else Files.isRegularFile(direct)) {
            res.add(direct)
        }
        val packs: List<Path> = try {
            Files.list(dir).use { list ->
                list.filter { DATA_PACK.matcher(it.fileName.toString()).matches() && Files.isDirectory(it) }
                    .sorted().toList()
            }
        } catch (e: IOException) {
            log.error("Cannot list $dir: ${e.message}")
            return res
        }
        for (pack in packs) {
            res.addAll(entries(pack, name, folder))
        }
        return res
    }

    private fun addQuestParts(root: WzDirectory, questData: Path) {
        if (!Files.isDirectory(questData) || root.getImage("Check.img") != null) {
            return
        }
        for (part in QUEST_PARTS) {
            val image = WzImage(part + ".img", 0, 0, 0)
            image.setXmlSource { img -> readQuestPart(questData, part, img) }
            root.putChild(image)
        }
    }

    private fun readImage(file: Path, image: WzImage) {
        try {
            BufferedInputStream(Files.newInputStream(file)).use { input -> readImage(input, file, image) }
        } catch (e: IOException) {
            log.error(String.format("Cannot read %s: %s%n", file, e.message))
        }
    }

    private fun readImage(input: InputStream, file: Path, image: WzImage) {
        try {
            val r = FACTORY.createXMLStreamReader(input)
            try {
                if (!nextStart(r)) {
                    return
                }
                // children of the root element are the image's properties
                while (r.hasNext()) {
                    val ev = r.next()
                    if (ev == XMLStreamConstants.START_ELEMENT) {
                        val prop = readProperty(r, null)
                        if (prop != null) {
                            image.addChild(prop)
                        }
                    } else if (ev == XMLStreamConstants.END_ELEMENT) {
                        break
                    }
                }
            } finally {
                r.close()
            }
        } catch (e: XMLStreamException) {
            log.error(String.format("Cannot read %s: %s%n", file, e.message))
        }
    }

    /**
     * Fills a Check/Act/QuestInfo/Say image with one child per quest (named after the quest id), taken from
     * QuestData/&lt;id&gt;.img.
     */
    private fun readQuestPart(questData: Path, part: String, image: WzImage) {
        val files: List<Path> = try {
            Files.list(questData).use { list -> list.filter { it.fileName.toString().endsWith(".xml") }.sorted().toList() }
        } catch (e: IOException) {
            log.error(String.format("Cannot list %s: %s%n", questData, e.message))
            return
        }
        for (file in files) {
            val questId = file.fileName.toString().replace(".xml", "").replace(".img", "")
            try {
                BufferedInputStream(Files.newInputStream(file)).use { input -> readQuestPart(input, file, questId, part, image) }
            } catch (e: IOException) {
                log.error(String.format("Cannot read %s: %s%n", file, e.message))
            }
        }
    }

    private fun readQuestPart(input: InputStream, file: Path, questId: String, part: String, image: WzImage) {
        try {
            val r = FACTORY.createXMLStreamReader(input)
            try {
                if (!nextStart(r)) {
                    return
                }
                while (r.hasNext()) {
                    val ev = r.next()
                    if (ev == XMLStreamConstants.START_ELEMENT) {
                        if (part == r.getAttributeValue(null, "name")) {
                            val prop = readProperty(r, questId)
                            if (prop != null) {
                                image.addChild(prop)
                            }
                            break
                        }
                        skipElement(r)
                    } else if (ev == XMLStreamConstants.END_ELEMENT) {
                        break
                    }
                }
            } finally {
                r.close()
            }
        } catch (e: XMLStreamException) {
            log.error(String.format("Cannot read %s: %s%n", file, e.message))
        }
    }

    @Throws(XMLStreamException::class)
    private fun nextStart(r: XMLStreamReader): Boolean {
        while (r.hasNext()) {
            if (r.next() == XMLStreamConstants.START_ELEMENT) {
                return true
            }
        }
        return false
    }

    /** Reads the element the reader is on (and its children); leaves the reader on its end tag. */
    @Throws(XMLStreamException::class)
    private fun readProperty(r: XMLStreamReader, nameOverride: String?): WzProperty<*>? {
        val tag = r.localName
        val name = nameOverride ?: r.getAttributeValue(null, "name")
        val value = r.getAttributeValue(null, "value")
        val prop: WzProperty<*>
        // the whole tree this builds is a tree of properties, so the collected containers are typed as such
        var container = false
        when (tag) {
            "imgdir", "dir" -> {
                prop = WzProperty<Any?>(name, null, WzProperty.Type.SUB_PROPERTY, true)
                container = true
            }

            "canvas", "png" -> {
                prop = WzProperty<PNG>(name, null, WzProperty.Type.CANVAS, true)
                container = true
            }

            "extended", "convex" -> {
                prop = WzProperty<Any?>(name, null, WzProperty.Type.CONVEX, true)
                container = true
            }

            "int", "int32" -> prop =
                WzProperty(name, parseLong(value).toInt(), WzProperty.Type.COMPRESSED_INTEGER)
            "short", "int16" -> prop =
                WzProperty(name, parseLong(value).toShort(), WzProperty.Type.UNSIGNED_SHORT)
            "long", "int64" -> prop = WzProperty(name, parseLong(value), WzProperty.Type.COMPRESSED_LONG)
            "float", "single" -> prop =
                WzProperty(name, parseDouble(value).toFloat(), WzProperty.Type.BYTE_FLOAT)
            "double" -> prop = WzProperty(name, parseDouble(value), WzProperty.Type.DOUBLE)
            "string" -> prop = WzProperty(name, value ?: "", WzProperty.Type.STRING)
            "uol" -> prop = WzProperty<String?>(name, value, WzProperty.Type.UOL)
            "vector" -> prop = WzProperty(name, parseVector(r, value), WzProperty.Type.VECTOR)
            "sound" -> prop = WzProperty<MP3>(name, null, WzProperty.Type.SOUND)
            "null" -> prop = WzProperty<Any?>(name, null, WzProperty.Type.NULL)
            else -> {
                if (value != null) {
                    prop = WzProperty(name, value, WzProperty.Type.STRING)
                } else {
                    prop = WzProperty<Any?>(name, null, WzProperty.Type.SUB_PROPERTY, true)
                    container = true
                }
            }
        }
        while (r.hasNext()) {
            val ev = r.next()
            if (ev == XMLStreamConstants.START_ELEMENT) {
                if (container) {
                    val child = readProperty(r, null)
                    if (child != null) {
                        prop.addChild(child)
                    }
                } else {
                    skipElement(r)
                }
            } else if (ev == XMLStreamConstants.END_ELEMENT) {
                break
            }
        }
        return if (name == null) null else prop
    }

    @Throws(XMLStreamException::class)
    private fun skipElement(r: XMLStreamReader) {
        var depth = 1
        while (depth > 0 && r.hasNext()) {
            val ev = r.next()
            if (ev == XMLStreamConstants.START_ELEMENT) {
                depth++
            } else if (ev == XMLStreamConstants.END_ELEMENT) {
                depth--
            }
        }
    }

    private fun parseVector(r: XMLStreamReader, value: String?): Point {
        var x = r.getAttributeValue(null, "x")
        var y = r.getAttributeValue(null, "y")
        if ((x == null || y == null) && value != null) {
            val split = value.split(",")
            if (split.size == 2) {
                x = split[0]
                y = split[1]
            }
        }
        return Point(parseLong(x).toInt(), parseLong(y).toInt())
    }

    private fun parseLong(value: String?): Long {
        if (value.isNullOrBlank()) {
            return 0
        }
        val v = value.trim()
        return try {
            v.toLong()
        } catch (e: NumberFormatException) {
            try {
                v.toDouble().toLong()
            } catch (e2: NumberFormatException) {
                0
            }
        }
    }

    private fun parseDouble(value: String?): Double {
        if (value.isNullOrBlank()) {
            return 0.0
        }
        return try {
            value.trim().toDouble()
        } catch (e: NumberFormatException) {
            0.0
        }
    }
}
