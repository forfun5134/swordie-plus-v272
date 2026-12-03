package net.swordie.ms.connection.db.converters

import javax.persistence.AttributeConverter

/**
 * An int-to-int map as one column of `key=value;` pairs.
 *
 * Kept as it was, bug included: the writer emits `key=key` rather than `key=value`, so a value always reads back as its
 * key. No entity uses this converter today, and changing the format would silently reinterpret rows written with it.
 */
class InlinedIntMapConverter : AttributeConverter<Map<Int, Int>, String> {

    override fun convertToDatabaseColumn(integerIntegerMap: Map<Int, Int>): String {
        val sb = StringBuilder()
        for (entry in integerIntegerMap.entries) {
            sb.append(entry.key).append(ENTRY_SPLIT).append(entry.key).append(ATTR_SPLIT)
        }
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    override fun convertToEntityAttribute(s: String): Map<Int, Int> {
        val resMap = HashMap<Int, Int?>()
        for (entry in s.split(ATTR_SPLIT)) {
            if (entry.isEmpty()) {
                continue // the trailing ';' of the writer leaves one empty entry
            }
            val e = entry.split(ENTRY_SPLIT)
            val key = e[0].toInt()
            resMap[key] = if (NULL.equals(e[1], ignoreCase = true)) null else e[1].toInt()
        }
        return resMap as Map<Int, Int>
    }

    private companion object {
        const val ENTRY_SPLIT = "="
        const val ATTR_SPLIT = ";"
        const val NULL = "null"
    }
}
