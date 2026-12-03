package net.swordie.ms.connection.db.converters

import javax.persistence.AttributeConverter

/**
 * A list of ints as one comma-separated column ("1,22,333"; "" for none, null for null).
 *
 * Also the parser the set converter uses, so a list and a set column always read the same.
 */
class InlinedIntArrayConverter : AttributeConverter<List<Int>, String> {

    override fun convertToDatabaseColumn(integers: List<Int>?): String? = toDbColumn(integers)

    override fun convertToEntityAttribute(s: String?): List<Int>? = fromDbColumn(s)

    companion object {

        /** @return the ints comma-separated ("" for none, null for null) */
        @JvmStatic
        fun join(integers: Collection<Int>?): String? {
            if (integers == null) {
                return null
            }
            return integers.joinToString(",")
        }

        @JvmStatic
        fun toDbColumn(integers: List<Int>?): String? = join(integers)

        @JvmStatic
        fun fromDbColumn(s: String?): List<Int>? {
            if (s == null) {
                return null
            }
            val split = s.split(",")
            return if (split.isNotEmpty() && split[0].isNotEmpty()) split.map { it.toInt() } else ArrayList()
        }
    }
}
