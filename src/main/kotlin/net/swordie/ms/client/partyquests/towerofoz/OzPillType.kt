package net.swordie.ms.client.partyquests.towerofoz

/** An Oz tower pill: the item's number and how much time it adds. */
enum class OzPillType(private val v: Int, private val timeExtension: Int) {
    // Prescription (Untradable)
    Prescription_ReallyNotVeryStupidAtAll(1, 2),
    Prescription_LessStupid(2, 5),
    Prescription_KindaStupid(3, 8),
    Prescription_PrettyStupid(4, 13),
    Prescription_PantsOnHeadStupid(5, 16),

    // Generic (Tradable)
    Generic_ReallyNotVeryStupidAtAll(101, 2),
    Generic_LessStupid(102, 4),
    Generic_KindaStupid(103, 6),
    Generic_PrettyStupid(104, 8),
    Generic_PantsOnHeadStupid(105, 10);

    fun getVal(): Int = v

    /** @return the extension in seconds */
    fun getTimeExtension(): Int = timeExtension * 60

    companion object {
        /** @return the pill with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): OzPillType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
