package net.swordie.webapi.site

import net.swordie.ms.ServerConstants
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.security.SecureRandom
import java.time.LocalDate
import java.util.Comparator
import java.util.HexFormat
import java.util.LinkedHashMap
import java.util.Locale
import java.util.regex.Pattern

/**
 * The launcher's news: resources/news.json, edited by hand or through PUT /api/admin/news.
 * {"news": [{"date": "...", "title": "...", "text": "..."}], "knownIssues": [{"title": "...", "text": "..."}],
 *  "slides": [{"id": "...", "title": "...", "line": "...", "image": "<file>", "link": "https://...", "date": "..."}]}
 *
 * Slides come back newest first. Their images live in resources/news-images and are served at
 * /api/public/news/image/{file}.
 */
object News {

    private val FILE: Path = Path.of(ServerConstants.RESOURCES_DIR, "news.json")

    @JvmField
    val IMAGE_DIR: Path = Path.of(ServerConstants.RESOURCES_DIR, "news-images").toAbsolutePath().normalize()

    @JvmField
    val MAX_IMAGE_BYTES: Int = 3 * 1024 * 1024

    @JvmField
    val MAX_SLIDES: Int = 12

    private val IMAGE_NAME = Pattern.compile("^[A-Za-z0-9_-]{1,64}\\.(png|jpg|jpeg|webp)$")
    private val SLIDE_ID = Pattern.compile("^[A-Za-z0-9_-]{1,40}$")
    private val DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$")
    private val random = SecureRandom()
    private var cached: Map<String, Any?>? = null
    private var cachedStamp: Long = -1

    @JvmStatic
    @Synchronized
    fun get(): Map<String, Any?> {
        try {
            val stamp = if (Files.exists(FILE)) Files.getLastModifiedTime(FILE).toMillis() else 0L
            if (stamp != cachedStamp) {
                val m: MutableMap<String, Any?> = if (stamp == 0L) {
                    LinkedHashMap()
                } else {
                    LinkedHashMap(JSONObject(Files.readString(FILE, StandardCharsets.UTF_8)).toMap())
                }
                m.putIfAbsent("news", listOf<Any>())
                m.putIfAbsent("knownIssues", listOf<Any>())
                m["slides"] = newestFirst(m["slides"])
                cached = m
                cachedStamp = stamp
            }
        } catch (e: Exception) {
            val m = LinkedHashMap<String, Any?>()
            m["news"] = listOf<Any>()
            m["knownIssues"] = listOf<Any>()
            m["slides"] = listOf<Any>()
            m["error"] = "news.json couldn't be read"
            return m
        }
        return cached!!
    }

    /** Replaces the parts the body has (news, knownIssues, slides); the others stay as they are. */
    @JvmStatic
    @Synchronized
    @Throws(IOException::class)
    fun save(body: Map<String, Any?>) {
        val current = get()
        if (current.containsKey("error") && Files.exists(FILE)) {
            throw IOException("news.json couldn't be read, so it wasn't overwritten")
        }
        val o = JSONObject()
        o.put("news", if (body.containsKey("news")) body["news"] else current["news"])
        o.put("knownIssues", if (body.containsKey("knownIssues")) body["knownIssues"] else current["knownIssues"])
        o.put("slides", if (body.containsKey("slides")) cleanSlides(body["slides"]) else current["slides"])
        Files.writeString(FILE, o.toString(2), StandardCharsets.UTF_8)
        cachedStamp = -1
    }

    private fun newestFirst(slides: Any?): List<Any> {
        if (slides !is List<*>) {
            return listOf()
        }
        val out = ArrayList<Any?>(slides)
        out.sortWith(
            Comparator.comparing<Any?, String> { s ->
                if (s is Map<*, *> && s["date"] != null) s["date"].toString() else ""
            }.reversed()
        )
        @Suppress("UNCHECKED_CAST")
        return out as List<Any>
    }

    private fun cleanSlides(slides: Any?): JSONArray {
        if (slides !is List<*>) {
            throw IllegalArgumentException("slides must be a list.")
        }
        if (slides.size > MAX_SLIDES) {
            throw IllegalArgumentException("Up to $MAX_SLIDES slides.")
        }
        val out = JSONArray()
        val ids = HashSet<String>()
        for (item in slides) {
            if (item !is Map<*, *>) {
                throw IllegalArgumentException("Every slide must be an object.")
            }
            val title = text(item["title"], 80)
            val line = text(item["line"], 200)
            if (title.isEmpty()) {
                throw IllegalArgumentException("Every slide needs a title.")
            }
            var id = text(item["id"], 40)
            if (!SLIDE_ID.matcher(id).matches() || !ids.add(id)) {
                do {
                    id = randomHex(6)
                } while (!ids.add(id))
            }
            var image = text(item["image"], 200)
            if (image.isNotEmpty()) {
                image = image.substring(image.lastIndexOf('/') + 1)
                if (!isImageName(image)) {
                    throw IllegalArgumentException("Bad image name: $image")
                }
            }
            val link = text(item["link"], 300)
            if (link.isNotEmpty() && !link.matches("(?i)^https?://[^\\s\"'<>]+$".toRegex())) {
                throw IllegalArgumentException("A link must start with http:// or https://.")
            }
            var date = text(item["date"], 10)
            if (!DATE.matcher(date).matches()) {
                date = LocalDate.now().toString() // hardcode-ok
            }
            val slide = JSONObject()
            slide.put("id", id)
            slide.put("title", title)
            slide.put("line", line)
            slide.put("image", image)
            slide.put("link", link)
            slide.put("date", date)
            out.put(slide)
        }
        return out
    }

    private fun text(v: Any?, max: Int): String {
        val s = if (v == null) "" else v.toString().replace("[\\r\\n\\t]+".toRegex(), " ").trim()
        return if (s.length > max) s.substring(0, max) else s
    }

    private fun randomHex(bytes: Int): String {
        val b = ByteArray(bytes)
        random.nextBytes(b)
        return HexFormat.of().formatHex(b)
    }

    @JvmStatic
    fun isImageName(name: String?): Boolean = name != null && IMAGE_NAME.matcher(name).matches()

    @JvmStatic
    fun contentType(name: String): String {
        val lower = name.lowercase(Locale.ROOT)
        if (lower.endsWith(".png")) {
            return "image/png"
        }
        if (lower.endsWith(".webp")) {
            return "image/webp"
        }
        return "image/jpeg"
    }

    /** A slide image's bytes, or null if there is no such image. */
    @JvmStatic
    @Throws(IOException::class)
    fun image(name: String?): ByteArray? {
        if (!isImageName(name)) {
            return null
        }
        val file = IMAGE_DIR.resolve(name!!).normalize()
        if (!file.startsWith(IMAGE_DIR) || !Files.isRegularFile(file) || Files.size(file) > MAX_IMAGE_BYTES) {
            return null
        }
        return Files.readAllBytes(file)
    }

    /** Stores an uploaded image under a new random name, typed by its contents; returns the file name. */
    @JvmStatic
    @Throws(IOException::class)
    fun saveImage(data: ByteArray?): String {
        if (data == null || data.isEmpty()) {
            throw IllegalArgumentException("The image is empty.")
        }
        if (data.size > MAX_IMAGE_BYTES) {
            throw IllegalArgumentException("Images can be up to " + MAX_IMAGE_BYTES / (1024 * 1024) + " MB.")
        }
        val ext = sniff(data)
        if (ext == null) {
            throw IllegalArgumentException("Only PNG, JPG or WebP images.")
        }
        Files.createDirectories(IMAGE_DIR)
        val name = "slide-" + randomHex(8) + "." + ext
        Files.write(IMAGE_DIR.resolve(name), data)
        return name
    }

    private fun sniff(d: ByteArray): String? {
        if (d.size > 8 && (d[0].toInt() and 0xFF) == 0x89 && d[1] == 'P'.code.toByte()
            && d[2] == 'N'.code.toByte() && d[3] == 'G'.code.toByte()
        ) {
            return "png"
        }
        if (d.size > 3 && (d[0].toInt() and 0xFF) == 0xFF && (d[1].toInt() and 0xFF) == 0xD8
            && (d[2].toInt() and 0xFF) == 0xFF
        ) {
            return "jpg"
        }
        if (d.size > 12 && d[0] == 'R'.code.toByte() && d[1] == 'I'.code.toByte() && d[2] == 'F'.code.toByte()
            && d[3] == 'F'.code.toByte()
            && d[8] == 'W'.code.toByte() && d[9] == 'E'.code.toByte()
            && d[10] == 'B'.code.toByte() && d[11] == 'P'.code.toByte()
        ) {
            return "webp"
        }
        return null
    }
}
