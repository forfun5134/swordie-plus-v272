package net.swordie.ms.constants

/**
 * The Elite Champion mobs and their orb, from
 * https://strategywiki.org/wiki/MapleStory/Elite_Monsters_and_Elite_Bosses
 */
object EliteChampionConstants {

    const val ELITE_CHAMPION_ORB: Int = 2023927

    /**
     * Illusion Flower.
     *
     * Spawned at a random location; Killer Bees spawn on the edges of the field and slowly kill it. Killing every
     * bee is a success, letting the flower die a failure.
     */
    const val ILLUSION_FLOWER: Int = 8220110

    const val KILLER_BEE: Int = 8220111

    const val DAMAGE_PER_HIT: Int = 10
    const val ILLUSION_FLOWER_HP: Int = 1_000

    @JvmStatic
    fun isIllusionFlower(mobTemplateId: Int): Boolean = mobTemplateId == ILLUSION_FLOWER
}
