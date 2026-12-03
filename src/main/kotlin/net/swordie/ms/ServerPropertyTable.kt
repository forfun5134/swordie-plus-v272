package net.swordie.ms

import net.swordie.ms.loaders.DataTable
import java.net.URI
import java.net.URISyntaxException
import java.util.Locale
import java.util.function.Supplier

/**
 * The server.properties settings a server owner may change from the launcher
 * (resources/data/server-properties.tsv).
 */
object ServerPropertyTable {

    const val TABLE: String = "server-properties"

    enum class Type {
        BOOL, INT, LONG, TEXT, URL, LIST, CHOICE;

        fun id(): String = name.lowercase(Locale.ROOT)

        companion object {
            @JvmStatic
            fun of(cell: String): Type = valueOf(cell.trim().uppercase(Locale.ROOT))
        }
    }

    class Setting(
        private val key: String,
        private val type: Type,
        private val choices: List<String>,
        private val section: String,
        private val simple: Boolean,
        private val restart: Boolean,
        private val label: String,
        private val description: String,
    ) {

        fun key(): String = key

        fun type(): Type = type

        fun choices(): List<String> = choices

        fun section(): String = section

        fun simple(): Boolean = simple

        fun restart(): Boolean = restart

        fun label(): String = label

        fun description(): String = description

        /**
         * @return the value as it is written to the file
         * @throws IllegalArgumentException with a message naming the key when the value doesn't fit the type
         */
        fun normalize(value: String): String {
            if (value.any { it < ' ' }) {
                throw IllegalArgumentException("$key: the value must be one line of text.")
            }
            val v = value.trim()
            return when (type) {
                Type.BOOL -> {
                    if (!v.equals("true", ignoreCase = true) && !v.equals("false", ignoreCase = true)) {
                        throw IllegalArgumentException("$key is true or false.")
                    }
                    v.lowercase(Locale.ROOT)
                }

                Type.INT -> try {
                    v.toInt().toString()
                } catch (e: NumberFormatException) {
                    throw IllegalArgumentException("$key is a whole number.")
                }

                Type.LONG -> try {
                    v.toLong().toString()
                } catch (e: NumberFormatException) {
                    throw IllegalArgumentException("$key is a whole number.")
                }

                Type.CHOICE -> if (!choices.contains(v)) {
                    throw IllegalArgumentException("$key is one of " + choices.joinToString(", ") + ".")
                } else {
                    v
                }

                Type.URL -> httpUrl(v)

                Type.LIST -> v.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")

                Type.TEXT -> v
            }
        }

        private fun httpUrl(v: String): String {
            val refusal = "$key is a web address starting with http:// or https://."
            val uri: URI = try {
                URI(v)
            } catch (e: URISyntaxException) {
                throw IllegalArgumentException(refusal, e)
            }
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: ""
            if ((scheme == "http" || scheme == "https") && uri.host != null && uri.rawUserInfo == null) {
                return v
            }
            throw IllegalArgumentException(refusal)
        }

        override fun toString(): String =
            "Setting[key=$key, type=$type, choices=$choices, section=$section, simple=$simple, restart=$restart, " +
                "label=$label, description=$description]"

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Setting) return false
            return key == other.key && type == other.type && choices == other.choices && section == other.section &&
                simple == other.simple && restart == other.restart && label == other.label &&
                description == other.description
        }

        /** As the record's: the same fields as [equals], or two equal settings could hash apart. */
        override fun hashCode(): Int =
            listOf(key, type, choices, section, simple, restart, label, description).hashCode()
    }

    private val SETTINGS: Supplier<Map<String, Setting>> =
        DataTable.cached(TABLE) { table -> build(table) }

    /** @return every setting by key, in the table's order */
    @JvmStatic
    fun settings(): Map<String, Setting> = SETTINGS.get()

    @JvmStatic
    fun build(table: DataTable): Map<String, Setting> {
        val res = LinkedHashMap<String, Setting>()
        for (row in table.rows()) {
            val choices = row.str("choices").trim()
            val choicesList: List<String> =
                if (choices.isEmpty()) listOf() else choices.split(",").map { it.trim() }
            val s = Setting(
                row.str("key").trim(),
                Type.of(row.str("type")),
                choicesList,
                row.str("section").trim(),
                row.b("simple"),
                row.b("restart"),
                row.str("label").trim(),
                row.str("description").trim(),
            )
            if (res.put(s.key(), s) != null) {
                throw IllegalArgumentException("$TABLE: " + s.key() + " is listed twice (line " + row.line() + ")")
            }
        }
        return res
    }
}
