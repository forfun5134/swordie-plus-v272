package net.swordie.ms.connection.db.converters

import javax.persistence.AttributeConverter

/** A list of strings as one comma-separated column ("" for none, null for null). */
class InlinedStringArrayConverter : AttributeConverter<List<String>, String> {

    override fun convertToDatabaseColumn(strs: List<String>?): String? = toDbColumn(strs)

    override fun convertToEntityAttribute(s: String?): List<String>? = fromDbColumn(s)

    companion object {

        /** @return the strings comma-separated ("" for none, null for null) */
        @JvmStatic
        fun toDbColumn(strs: List<String>?): String? {
            if (strs == null) {
                return null
            }
            return strs.joinToString(",")
        }

        @JvmStatic
        fun fromDbColumn(s: String?): List<String>? {
            if (s == null) {
                return null
            }
            val split = s.split(",")
            return if (split.isNotEmpty() && split[0].isNotEmpty()) ArrayList(split) else ArrayList()
        }
    }
}
