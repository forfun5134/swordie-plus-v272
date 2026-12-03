package net.swordie.ms.connection.db.converters

import javax.persistence.AttributeConverter

/** A set of ints as one comma-separated column, written exactly like [InlinedIntArrayConverter]. */
class InlinedIntSetConverter : AttributeConverter<Set<Int>, String> {

    override fun convertToDatabaseColumn(integers: Set<Int>?): String? =
        InlinedIntArrayConverter.join(integers)

    override fun convertToEntityAttribute(s: String?): Set<Int>? = fromDbColumn(s)

    companion object {

        @JvmStatic
        fun toDbColumn(integers: Set<Int>?): String? = InlinedIntArrayConverter.join(integers)

        @JvmStatic
        fun fromDbColumn(s: String?): Set<Int>? {
            if (s == null) {
                return null
            }
            val split = s.split(",")
            return if (split.isNotEmpty() && split[0].isNotEmpty()) split.map { it.toInt() }.toHashSet() else HashSet()
        }
    }
}
