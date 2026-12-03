package net.swordie.ms.client.character.union

/**
 * What a Legion board request (In UNION_ASSIGN_REQUEST) does with the preset it names.
 */
enum class UnionAssignType(val `val`: Int) {
    Save(0),
    Apply(2),

    ;

    fun getVal(): Int = `val`

    companion object {
        @JvmStatic
        fun getByVal(value: Int): UnionAssignType? = entries.firstOrNull { it.getVal() == value }
    }
}
