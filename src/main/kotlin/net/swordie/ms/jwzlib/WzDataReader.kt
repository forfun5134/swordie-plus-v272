package net.swordie.ms.jwzlib

import net.swordie.ms.ServerConstants
import net.swordie.ms.jwzlib.common.WzHeader
import net.swordie.ms.jwzlib.io.WzBufferInputStream
import net.swordie.ms.jwzlib.io.WzInputStream
import net.swordie.ms.jwzlib.io.WzMappedInputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.ArrayDeque
import java.util.Arrays
import java.util.Locale
import java.util.regex.Pattern

/**
 * Reads the 64-bit client's Data folder as it is installed, so a copy of it can be the server's wz folder:
 *
 *  - `Data\<Cat>\[<sub>\...]<X>.ini` + `<X>_000.wz`, `<X>_001.wz`, ...: the parts of one folder, merged into
 *    `<Cat>.wz\<sub>\...`. The .ini holds the last part number (LastWzIndex|n); with -1 the data is in `<X>.wz`
 *    itself. A .wz with no .ini of its own is read whole.
 *  - `Data\Packs\<Cat>_00000.ms`, ...: packed images, placed by their path (Skill/MobSkill/100.img goes to
 *    Skill.wz\MobSkill).
 *  - `_Canvas` folders (bitmaps only) are left out, like the XML export does.
 *
 * A split name (Mob001.wz, Mob2.wz, Map002.wz) opens the whole category, as with an XML export.
 */
internal object WzDataReader {

    private val TRAILING_DIGITS = Pattern.compile("^(.*?)\\d*$")
    private val PART = Pattern.compile(".+_\\d{3}\\.wz", Pattern.CASE_INSENSITIVE)
    private val LAST_INDEX = Pattern.compile("\\s*LastWzIndex\\s*\\|\\s*(-?\\d+)\\s*", Pattern.CASE_INSENSITIVE)
    private val QUEST_PARTS = arrayOf("Check", "Act", "QuestInfo", "Say")

    /** Base and index files without data are tiny; a part this small that doesn't parse is skipped quietly. */
    private const val SMALL_FILE = 4096L
    private const val CANVAS = "_Canvas"

    @Volatile
    private var knownVersion: Int = 0

    /**
     * @return the category folder of a Data-style copy for this .wz path (wz/Mob001.wz -> wz/Mob), or null
     */
    fun findCategory(wz: Path): Path? {
        val parent = wz.toAbsolutePath().parent ?: return null
        val cat = category(wz.fileName.toString())
        val dir = parent.resolve(cat)
        if (Files.isDirectory(dir) && (Files.exists(dir.resolve("$cat.ini")) || Files.exists(dir.resolve("$cat.wz")))) {
            return dir
        }
        return null
    }

    /** Etc.wz -> Etc, Mob001.wz -> Mob, Map002.wz -> Map */
    fun category(fileName: String): String {
        val name = if (fileName.lowercase(Locale.ROOT).endsWith(".wz")) {
            fileName.substring(0, fileName.length - 3)
        } else {
            fileName
        }
        val m = TRAILING_DIGITS.matcher(name)
        return if (m.matches() && m.group(1).isNotEmpty()) m.group(1) else name
    }

    /** @return whether the folder looks like a copy of a 64-bit client's Data folder */
    fun isDataFolder(dir: Path): Boolean {
        val base = dir.resolve("Base")
        return Files.isDirectory(base) &&
            (Files.exists(base.resolve("Base.ini")) || Files.exists(base.resolve("Base.wz"))) ||
            Files.isDirectory(dir.resolve("Packs")) && Files.isDirectory(dir.resolve("Etc"))
    }

    fun readCategory(catDir: Path, name: String): WzDirectory {
        val root = WzDirectory(name)
        addFolder(root, catDir)
        addPacks(root, catDir)
        sort(root)
        if (catDir.fileName.toString().equals("Quest", ignoreCase = true)) {
            addQuestParts(root)
        }
        return root
    }

    private fun addFolder(target: WzDirectory, dir: Path) {
        val entries = list(dir)
        val withIni = ArrayList<String>()
        for (p in entries) {
            val fn = p.fileName.toString()
            if (!Files.isRegularFile(p) || !fn.lowercase(Locale.ROOT).endsWith(".ini")) {
                continue
            }
            val base = fn.substring(0, fn.length - 4)
            withIni.add(base.lowercase(Locale.ROOT))
            val last = lastIndex(p)
            var anyPart = false
            for (i in 0..last) {
                val part = dir.resolve(String.format("%s_%03d.wz", base, i))
                if (Files.isRegularFile(part)) {
                    addWzFile(target, part)
                    anyPart = true
                }
            }
            val whole = dir.resolve("$base.wz")
            if (!anyPart && Files.isRegularFile(whole)) {
                addWzFile(target, whole)
            }
        }
        for (p in entries) {
            val fn = p.fileName.toString()
            if (Files.isRegularFile(p) && fn.lowercase(Locale.ROOT).endsWith(".wz") && !PART.matcher(fn).matches() &&
                !withIni.contains(fn.substring(0, fn.length - 3).lowercase(Locale.ROOT))
            ) {
                addWzFile(target, p)
            }
        }
        for (p in entries) {
            val fn = p.fileName.toString()
            if (Files.isDirectory(p) && !fn.equals(CANVAS, ignoreCase = true)) {
                addFolder(childDir(target, fn), p)
            }
        }
    }

    private fun addPacks(root: WzDirectory, catDir: Path) {
        val packs = catDir.parent.resolve("Packs")
        if (!Files.isDirectory(packs)) {
            return
        }
        val prefix = catDir.fileName.toString().lowercase(Locale.ROOT) + "_"
        for (p in list(packs)) {
            val fn = p.fileName.toString().lowercase(Locale.ROOT)
            if (!fn.startsWith(prefix) || !fn.endsWith(".ms") ||
                !fn.substring(prefix.length, fn.length - 3).matches(Regex("\\d+"))
            ) {
                continue
            }
            val pack = try {
                WzMsPack.open(p)
            } catch (e: IOException) {
                throw WzDataException("Cannot read $p (${e.message}). $COPY_AGAIN")
            } catch (e: RuntimeException) {
                throw WzDataException("Cannot read $p (${e.message}). $COPY_AGAIN")
            }
            for (entry in pack.getEntries()) {
                val path = entry.name.split("/")
                var dir = root
                // the first part is the category itself
                for (i in 1 until path.size - 1) {
                    dir = childDir(dir, path[i])
                }
                val image = WzImage(entry.imageName(), 0, entry.size, 0)
                image.setXmlSource { img -> fillPacked(img, pack.read(entry)) }
                dir.putChild(image)
            }
        }
    }

    /** Where a part's root directory starts and how its offsets are hashed. */
    private class Layout(val header: WzHeader, val encVersion: Int) {

        val dirStart: Int = header.FILE_START + (if (encVersion >= 0) 2 else 0)

        /** files without the version number store string offsets one byte further on */
        val stringShift: Int = if (encVersion >= 0) 0 else 1
    }

    private val TEXT_IMAGE = "#Property".toByteArray(StandardCharsets.US_ASCII)

    /** A packed image is a binary .img, or (e.g. Skill/Recipe_9200.img) the client's "#Property" text form. */
    private fun fillPacked(image: WzImage, data: ByteArray) {
        if (data.isNotEmpty() && (data[0] == 0x73.toByte() || data[0] == 0x01.toByte() || data[0] == 0x1B.toByte())) {
            image.parse(WzBufferInputStream(data))
        } else if (Arrays.equals(data, 0, minOf(data.size, TEXT_IMAGE.size), TEXT_IMAGE, 0, TEXT_IMAGE.size)) {
            readTextImage(image, String(data, StandardCharsets.UTF_8))
        }
        // other text forms (Root <Property>) hold nothing the server reads
    }

    /** Lines of "name = value" and "name = {" ... "}"; numbers become ints (longs if they don't fit). */
    private fun readTextImage(image: WzImage, text: String) {
        val open = ArrayDeque<WzProperty<*>>()
        for (raw in text.split(Regex("\\r?\\n"))) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) {
                continue
            }
            if (line == "}") {
                open.poll()
                continue
            }
            val eq = line.indexOf(" = ")
            if (eq <= 0) {
                continue
            }
            val name = line.substring(0, eq).trim()
            val value = line.substring(eq + 3).trim()
            val prop: WzProperty<*>
            val container = value == "{"
            // the container branch names the type argument: a bare `null` value does not tell Kotlin what E is
            if (container) {
                prop = WzProperty<Any?>(name, null, WzProperty.Type.SUB_PROPERTY, true)
            } else if (value.matches(Regex("-?[0-9]{1,18}"))) {
                val v = value.toLong()
                prop = if (v == v.toInt().toLong()) {
                    WzProperty(name, v.toInt(), WzProperty.Type.COMPRESSED_INTEGER)
                } else {
                    WzProperty(name, v, WzProperty.Type.COMPRESSED_LONG)
                }
            } else {
                prop = WzProperty(name, value, WzProperty.Type.STRING)
            }
            if (open.isEmpty()) {
                image.addChild(prop)
            } else {
                open.peek()!!.addChild(prop)
            }
            if (container) {
                open.push(prop)
            }
        }
    }

    /** Parses one .wz part and merges its tree into target. */
    private fun addWzFile(target: WzDirectory, file: Path) {
        val size: Long = try {
            Files.size(file)
        } catch (e: IOException) {
            throw WzDataException("Cannot read $file (${e.message}). $COPY_AGAIN")
        }
        try {
            val input = WzMappedInputStream(file)
            val layout = readLayout(input, file) ?: return // no directory in it
            var version = knownVersion
            // a version number in the file settles the hash; without one, check the known hash still reads it
            val known = version != 0 && matches(layout, version) &&
                (layout.encVersion >= 0 || tryParse(input, layout, versionHash(version)))
            if (!known) {
                version = findVersion(input, layout, file)
                if (version == 0) {
                    if (size < SMALL_FILE) {
                        return // an index file with nothing in it
                    }
                    throw WzDataException(
                        "$file doesn't read as a v" + ServerConstants.VERSION + " client file. " + WRONG_VERSION
                    )
                }
                knownVersion = version
            }
            input.setHash(versionHash(version))
            parseDirectory(input, layout, layout.dirStart, target, 0)
        } catch (e: WzDataException) {
            throw e
        } catch (e: RuntimeException) {
            if (size < SMALL_FILE) {
                return
            }
            throw WzDataException("Cannot read $file ($e). $COPY_AGAIN")
        }
    }

    /** @return the layout, or null if the file has nothing past its header */
    private fun readLayout(input: WzInputStream, file: Path): Layout? {
        val h = WzHeader()
        input.seek(0)
        h.IDENT = input.readStringByLen(4)
        if ("PKG1" != h.IDENT) {
            throw WzDataException("$file is not a .wz file. $COPY_AGAIN")
        }
        h.FILE_SIZE = input.readInteger()
        input.skip(4)
        h.FILE_START = input.readInteger()
        input.setHeader(h)
        if (h.FILE_SIZE < 2) {
            return null
        }
        input.seek(h.FILE_START)
        val first = input.readShort().toInt() and 0xFFFF
        var noVersion = first > 0xFF
        if (!noVersion && first == 0x80) {
            input.seek(h.FILE_START)
            val v = input.readInteger()
            noVersion = v > 0 && (v and 0xFF) == 0 && v <= 0xFFFF
        }
        return Layout(h, if (noVersion) -1 else first)
    }

    /**
     * @return the client version whose hash reads this file (0 if none), the server's own first. A file with a
     * version number only takes versions that encrypt to it, which is how another client version shows.
     */
    private fun findVersion(input: WzInputStream, layout: Layout, file: Path): Int {
        if (layout.encVersion >= 0 && !matches(layout, ServerConstants.VERSION.toInt())) {
            throw WzDataException(
                "$file is from another client version, not v" + ServerConstants.VERSION + ". " + WRONG_VERSION
            )
        }
        val versions = ArrayList<Int>()
        versions.add(ServerConstants.VERSION.toInt())
        versions.add(ServerConstants.VERSION_FOR_WZ.toInt())
        for (v in 770 until 780) {
            versions.add(v)
        }
        for (v in versions) {
            if (matches(layout, v) && tryParse(input, layout, versionHash(v))) {
                return v
            }
        }
        return 0
    }

    private fun matches(layout: Layout, version: Int): Boolean =
        layout.encVersion < 0 || encryptedVersion(version) == layout.encVersion

    fun versionHash(version: Int): Int {
        var hash = 0
        for (c in version.toString()) {
            hash = (hash shl 5) + c.code + 1
        }
        return hash
    }

    fun encryptedVersion(version: Int): Int {
        val h = versionHash(version)
        return ((h ushr 24) xor (h ushr 16) xor (h ushr 8) xor h).inv() and 0xFF
    }

    /** A trial parse: the wrong hash gives offsets that point at noise rather than an image header. */
    private fun tryParse(input: WzInputStream, layout: Layout, hash: Int): Boolean {
        input.setHash(hash)
        val probe = WzDirectory("probe")
        try {
            parseDirectory(input, layout, layout.dirStart, probe, 0)
        } catch (e: RuntimeException) {
            return false
        }
        val first = firstImage(probe) ?: return true
        input.seek(first.getOffset())
        val b = input.read()
        return b == 0x73 || b == 0x01 || b == 0x1B
    }

    private fun firstImage(dir: WzDirectory): WzImage? {
        for (img in dir.getImages().values) {
            return img as WzImage
        }
        for (sub in dir.getDirectories().values) {
            val img = firstImage(sub as WzDirectory)
            if (img != null) {
                return img
            }
        }
        return null
    }

    private fun parseDirectory(input: WzInputStream, layout: Layout, offset: Int, target: WzDirectory, depth: Int) {
        if (depth > 64) {
            throw IllegalStateException("directory nesting too deep")
        }
        val h = layout.header
        input.seek(offset)
        val count = input.readCompressedInteger()
        if (count < 0 || count > 100_000) {
            throw IllegalStateException("bad entry count $count")
        }
        val dirNames = ArrayList<String>()
        val dirOffsets = ArrayList<Int>()
        for (i in 0 until count) {
            var type = input.readByte()
            val name: String
            val resume: Int
            if (type == 1.toByte()) {
                input.readInteger()
                input.readShort()
                input.readInteger()
                continue
            } else if (type == 2.toByte()) {
                val strOff = input.readInteger()
                resume = input.getPosition()
                input.seek(h.FILE_START + strOff + layout.stringShift)
                type = input.readByte()
                name = input.readString()
            } else if (type == 3.toByte() || type == 4.toByte()) {
                name = input.readString()
                resume = input.getPosition()
            } else {
                throw IllegalStateException("unknown directory entry type $type")
            }
            if (type != 3.toByte() && type != 4.toByte() || !plain(name)) {
                throw IllegalStateException("bad directory entry")
            }
            input.seek(resume)
            val size = input.readCompressedInteger()
            val checksum = input.readCompressedInteger()
            val off = input.readOffset()
            if (size < 0 || off < 0 || off.toLong() + size > h.FILE_SIZE.toLong() + h.FILE_START) {
                throw IllegalStateException("bad directory entry offset")
            }
            if (type == 3.toByte()) {
                dirNames.add(name)
                dirOffsets.add(off)
            } else {
                val img = WzImage(name, off, size, checksum)
                img.setStoredInput(input)
                target.putChild(img)
            }
        }
        for (i in dirNames.indices) {
            parseDirectory(input, layout, dirOffsets[i], childDir(target, dirNames[i]), depth + 1)
        }
    }

    private fun plain(s: String): Boolean {
        if (s.isEmpty()) {
            return false
        }
        for (c in s) {
            if (c.code < 0x20 || c.code >= 0x7F) {
                return false
            }
        }
        return true
    }

    private fun childDir(parent: WzDirectory, name: String): WzDirectory {
        val existing = parent.getDirectory(name)
        if (existing is WzDirectory) {
            return existing
        }
        val child = WzDirectory(name)
        parent.putChild(child)
        return child
    }

    /** Name order (as an XML export lists them), so the dat files come out the same from either. */
    private fun sort(dir: WzDirectory) {
        val children = ArrayList<WzObject<*, *>>()
        children.addAll(dir.getImages().values)
        children.addAll(dir.getDirectories().values)
        children.sortWith { a, b -> String.CASE_INSENSITIVE_ORDER.compare(a.getName(), b.getName()) }
        dir.getImages().clear()
        dir.getDirectories().clear()
        for (child in children) {
            dir.putChild(child)
            if (child is WzDirectory) {
                sort(child)
            }
        }
    }

    /** Quest.wz keeps one image per quest in QuestData; the loaders read Check/Act/QuestInfo/Say.img. */
    private fun addQuestParts(root: WzDirectory) {
        val questData = root.getDirectory("QuestData")
        if (questData !is WzDirectory || root.getImage("Check.img") != null) {
            return
        }
        for (part in QUEST_PARTS) {
            val image = WzImage("$part.img", 0, 0, 0)
            image.setXmlSource { img -> fillQuestPart(questData, part, img) }
            root.putChild(image)
        }
    }

    private fun fillQuestPart(questData: WzDirectory, part: String, target: WzImage) {
        for (obj in questData.getImages().values) {
            val quest = obj as WzImage
            val questId = quest.getName().replace(".img", "")
            val src = quest.getChild(part)
            if (src != null) {
                val copy = WzProperty<Any?>(
                    questId, src.getValue(), src.getPropertyType(), src.getChildren() != null,
                )
                val children = src.getChildren()
                if (children != null) {
                    for (child in ArrayList(children.values)) {
                        copy.addChild(child)
                    }
                }
                target.addChild(copy)
            }
            quest.unparse()
        }
    }

    private fun lastIndex(ini: Path): Int {
        try {
            for (line in Files.readAllLines(ini)) {
                val m = LAST_INDEX.matcher(line)
                if (m.matches()) {
                    return m.group(1).toInt()
                }
            }
        } catch (e: IOException) {
            // read as no parts
        } catch (e: NumberFormatException) {
            // read as no parts
        }
        return 0
    }

    private fun list(dir: Path): List<Path> = try {
        Files.list(dir).use { it.toList() }
    } catch (e: IOException) {
        throw WzDataException("Cannot list $dir (${e.message}).")
    }

    const val COPY_AGAIN: String = "Copy the client's Data folder into the wz folder again."

    // a `const val` cannot be built from ServerConstants.VERSION (a Short const), so this is a plain `val`
    val WRONG_VERSION: String = "The wz folder needs the Data folder of the v" + ServerConstants.VERSION +
        " client (64-bit, Steam build); copy it again from that client."

    /**
     * @return what's wrong with the wz folder for this .wz path, in one line, or null if nothing is
     */
    fun problem(wzDir: Path?, fileName: String): String {
        val setting = "data.wzDir in server.properties"
        if (wzDir == null || !Files.isDirectory(wzDir)) {
            return "The wz folder $wzDir doesn't exist. Copy everything in the client's Data folder into it, " +
                "or point $setting at the client's Data folder."
        }
        val nested = wzDir.resolve("Data")
        if (Files.isRegularFile(wzDir.resolve("MapleStory.exe"))) {
            return "$wzDir is the client folder; the server needs what's in its Data folder. Point $setting " +
                "at $nested, or copy that folder's contents into the wz folder."
        }
        if (isDataFolder(nested)) {
            return "The game data in $wzDir is one folder too deep: move everything in $nested " +
                "up into $wzDir (or point $setting at $nested)."
        }
        if (isDataFolder(wzDir)) {
            return "$wzDir has no " + category(fileName) + " folder. " + COPY_AGAIN
        }
        if (list(wzDir).isEmpty()) {
            return "The wz folder $wzDir is empty. Copy everything in the client's Data folder (Base, Etc, " +
                "Map, ..., Packs) into it."
        }
        return "No game data for $fileName in $wzDir. Copy everything in the client's Data folder " +
            "(Base, Etc, Map, ..., Packs) into it, or use an XML export (one folder per .wz)."
    }
}
