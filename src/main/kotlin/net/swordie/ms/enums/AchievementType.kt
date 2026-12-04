package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 3/24/2019.
 */
enum class AchievementType(private val v: Int) {

    ChangeInsignia(3),
    LoadInsignia(4),
    LoadRank(5),
    LoadAchievements(6),
    Refresh(7);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AchievementType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
