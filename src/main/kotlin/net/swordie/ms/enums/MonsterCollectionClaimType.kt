package net.swordie.ms.enums

/**
 * MONSTER_COLLECTION_COMPLETE_REWARD_REQ's kinds (v271 window 0x144972750 / 0x1449783d0 / 0x14497b0c0).
 */
enum class MonsterCollectionClaimType(private val v: Int) {

    Group(0),
    Page(1),
    Medal(3),
    Exploration(4);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): MonsterCollectionClaimType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
