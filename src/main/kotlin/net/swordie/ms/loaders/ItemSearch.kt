package net.swordie.ms.loaders

import java.util.Locale

/**
 * Finds items by name for the launcher's reward editor: exact name, then names starting with the text, then a word
 * starting with it, then names containing it.
 */
object ItemSearch {

    /** the fewest characters a text search needs; a query of digits only is an id and always searches */
    const val MIN_QUERY: Int = 2

    /** where a name matched, best first */
    private enum class Tier {
        ID, EXACT, PREFIX, WORD, CONTAINS,
    }

    private class Hit(val id: Int, val nameLength: Int, val tier: Tier)

    /**
     * @return the ids of the names that match the query, best match first; nothing for a query that is too short
     *
     * Ties go to the shorter name, then the lower id, so the order is stable across runs.
     */
    @JvmStatic
    fun ranked(names: Map<Int, String?>, query: String?): List<Int> {
        val text = query?.trim()?.lowercase(Locale.ROOT) ?: ""
        val digits = text.isNotEmpty() && text.all { it in '0'..'9' }
        if (text.length < MIN_QUERY && !digits) {
            return emptyList()
        }
        val idMatch = if (digits) asId(text) else null
        val hits = ArrayList<Hit>()
        for ((id, name) in names) {
            if (name == null) {
                continue
            }
            val tier = if (id == idMatch) Tier.ID else tierOf(name.lowercase(Locale.ROOT), text)
            if (tier != null) {
                hits.add(Hit(id, name.length, tier))
            }
        }
        hits.sortWith(
            compareBy<Hit> { it.tier }.thenBy { it.nameLength }.thenBy { it.id }
        )
        return hits.map { it.id }
    }

    private fun asId(digits: String): Int? = try {
        digits.toInt()
    } catch (e: NumberFormatException) {
        null
    }

    private fun tierOf(name: String, text: String): Tier? {
        if (name == text) {
            return Tier.EXACT
        }
        if (name.startsWith(text)) {
            return Tier.PREFIX
        }
        var at = name.indexOf(text)
        while (at >= 0) {
            if (at == 0 || !Character.isLetterOrDigit(name[at - 1])) {
                return Tier.WORD
            }
            at = name.indexOf(text, at + 1)
        }
        return if (name.contains(text)) Tier.CONTAINS else null
    }
}
