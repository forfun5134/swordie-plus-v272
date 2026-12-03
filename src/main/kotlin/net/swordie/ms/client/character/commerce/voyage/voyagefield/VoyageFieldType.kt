package net.swordie.ms.client.character.commerce.voyage.voyagefield

/** The commerce voyage field's events. */
enum class VoyageFieldType(private val v: Int) {
    VoyageStarted(4),
    VoyageCompleted(5),
    MobsEliminated(6),
    HordeTimer(7), // Stops sailing
    ShortenedVoyageDuration(8), // Starts sailing
    VoyageDuration(9);

    fun getVal(): Int = v

    companion object {
        /** @return the event with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): VoyageFieldType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
