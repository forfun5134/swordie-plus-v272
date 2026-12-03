package net.swordie.ms.client.rankings

/** The kinds of ranking the server keeps. */
enum class RankingType(private val v: Int) {
    /** Instance Rankings */
    Oz(1);

    fun getVal(): Int = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): RankingType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
