package net.swordie.ms.client.blacklist

/** Which blacklist a change is for. */
enum class BlackListTabType {
    Individual,
    Guild;

    companion object {
        /** @return the tab with this ordinal, or null */
        @JvmStatic
        fun getByOrdinal(ordinal: Int): BlackListTabType? = entries.firstOrNull { it.ordinal == ordinal }
    }
}
